package MyAccountingProgram.handlers;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

public class CurrencyHandler {
    private static final DateTimeFormatter API_OUT_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static CurrencyHandler instance;

    private final HttpClient httpClient;
    private Map<String, Double> exchangeRates = new HashMap<>(); 

    public CurrencyHandler() {
        this.httpClient = HttpClient.newHttpClient();
        this.exchangeRates = fetchRatesForDate(LocalDate.now());
        this.exchangeRates.put("UAH", 1.0);
    }

    public static CurrencyHandler getInstance() {
        if (instance == null) instance = new CurrencyHandler();
        return instance;
    }

    public double getExchangeRateForToday(String valcode) {
        return exchangeRates.getOrDefault(valcode, 1.0);
    }

    public Map<String, Double> fetchRatesForDate(LocalDate date) {
        Map<String, Double> rates = new HashMap<>();
        String url = String.format(
                "https://bank.gov.ua/NBUStatService/v1/statdirectory/exchange?date=%s&json",
                date.format(API_OUT_FORMAT)
        );

        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .GET()
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            
            rates = parseRatesByCurrency(response.body());
            rates.put("UAH", 1.0);
        } catch (Exception e) {
            e.printStackTrace();
        }
        return rates;
    }

    private Map<String, Double> parseRatesByCurrency(String json) {
        Map<String, Double> parsedRates = new LinkedHashMap<>();

        String[] entries = json.split("\\},\\{");
        Pattern ccPattern = Pattern.compile("\"cc\":\"([A-Z]{3})\"");
        Pattern ratePattern = Pattern.compile("\"rate\":([0-9.]+)");

        for (String entry : entries) {
            Matcher ccMatcher = ccPattern.matcher(entry);
            Matcher rateMatcher = ratePattern.matcher(entry);

            if (ccMatcher.find() && rateMatcher.find()) {
                String currencyCode = ccMatcher.group(1);
                double rate = Double.parseDouble(rateMatcher.group(1));
                parsedRates.put(currencyCode, rate);
            }
        }
        return parsedRates;
    }

    public List<Double> ConvertToUAH(Map<String, Double> currencyAmounts, LocalDate date) {
        Map<String, Double> dateRates = fetchRatesForDate(date);
        return currencyAmounts.entrySet().stream()
            .mapToDouble(entry -> {
                double amount = entry.getValue();
                String code = entry.getKey();
                double rate = dateRates.getOrDefault(code, 1.0);
                return amount * rate;
            })
            .boxed()
            .collect(Collectors.toList());
    }
}