package MyAccountingProgram.handlers;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import MyAccountingProgram.database.CurrencyRateController;

public class CurrencyHandler {

    private static final DateTimeFormatter API_OUT_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final DateTimeFormatter API_IN_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy");

    private final CurrencyRateController database;
    private final HttpClient httpClient;

    public CurrencyHandler() {
        this.database = new CurrencyRateController();
        this.httpClient = HttpClient.newHttpClient();
    }

    public Map<LocalDate, Double> getRatesFromDate(String valcode, LocalDate fromDate) {
        LocalDate today = LocalDate.now();

        if (!database.isDateCached(valcode, fromDate)) {
            Map<LocalDate, Double> fetchedRates = fetchRangeFromApi(valcode, fromDate, today);
            if (!fetchedRates.isEmpty()) database.saveRates(valcode, fetchedRates);
        }
        return database.loadRange(valcode, fromDate, today);
    }

    private Map<LocalDate, Double> fetchRangeFromApi(String valcode, LocalDate startDate, LocalDate endDate) {
        String url = String.format(
                "https://bank.gov.ua",
                startDate.format(API_OUT_FORMAT),
                endDate.format(API_OUT_FORMAT),
                valcode
        );

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .GET()
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());

            return parseJson(response.body());
        } catch (Exception e) {
            e.printStackTrace();
            return Map.of();
        }
    }

    private Map<LocalDate, Double> parseJson(String json) {
        Map<LocalDate, Double> parsedRates = new LinkedHashMap<>();

        String[] entries = json.split("\\},\\{");
        Pattern datePattern = Pattern.compile("\"exchangedate\":\"(\\d{2}\\.\\d{2}\\.\\d{4})\"");
        Pattern ratePattern = Pattern.compile("\"rate\":([0-9.]+)");

        for (String entry : entries) {
            Matcher dateMatcher = datePattern.matcher(entry);
            Matcher rateMatcher = ratePattern.matcher(entry);

            if (dateMatcher.find() && rateMatcher.find()) {
                LocalDate parsedDate = LocalDate.parse(dateMatcher.group(1), API_IN_FORMAT);
                double rate = Double.parseDouble(rateMatcher.group(1));
                parsedRates.put(parsedDate, rate);
            }
        }
        return parsedRates;
    }
}
