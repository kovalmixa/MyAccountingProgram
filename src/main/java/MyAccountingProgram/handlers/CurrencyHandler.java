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
    private final Map<String, Map<String, Double>> ratesCache = new HashMap<>(); 

    public CurrencyHandler() {
        this.httpClient = HttpClient.newHttpClient();
        LocalDate today = LocalDate.now();
        ratesCache.put(today.format(API_OUT_FORMAT), fetchRatesForDate(today));
    }

    public static CurrencyHandler getInstance() {
        if (instance == null) instance = new CurrencyHandler();
        return instance;
    }

    public Map<String, Double> getRatesForDate(LocalDate date) {
        String dateKey = date.format(API_OUT_FORMAT);
        
        if (ratesCache.containsKey(dateKey)) return ratesCache.get(dateKey);

        Map<String, Double> rates = fetchRatesForDate(date);
        ratesCache.put(dateKey, rates);
        return rates;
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
            rates.put("UAH", 1.0);
        }
        return rates;
    }

    private Map<String, Double> parseRatesByCurrency(String json) {
        Map<String, Double> parsedRates = new LinkedHashMap<>();
        
        // Экранируем слэши для Java-строк: \\} вместо \}
        Matcher matcher = Pattern.compile("\"cc\":\"([A-Z]{3})\"[^\\}]*\"rate\":([0-9.]+)").matcher(json);
        while (matcher.find()) {
            String currencyCode = matcher.group(1);
            double rate = Double.parseDouble(matcher.group(2));
            parsedRates.put(currencyCode, rate);
        }
        
        // Запасной вариант с правильным экранированием
        if (parsedRates.isEmpty()) {
            Matcher altMatcher = Pattern.compile("\"rate\":([0-9.]+)[^\\}]*\"cc\":\"([A-Z]{3})\"").matcher(json);
            while (altMatcher.find()) {
                double rate = Double.parseDouble(altMatcher.group(1));
                String currencyCode = altMatcher.group(2);
                parsedRates.put(currencyCode, rate);
            }
        }
        
        parsedRates.put("UAH", 1.0);
        return parsedRates;
    }

    public List<Double> ConvertToUAH(Map<String, Double> currencyAmounts, LocalDate date) {
        Map<String, Double> dateRates = getRatesForDate(date);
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