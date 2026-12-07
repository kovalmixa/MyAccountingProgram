package MyAccountingProgram.handlers;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import MyAccountingProgram.database.CurrencyRateController;

public class CurrencyHandler {
    private static final DateTimeFormatter API_OUT_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final DateTimeFormatter API_IN_FORMAT = DateTimeFormatter.ofPattern("dd.MM.yyyy");
    private static CurrencyHandler instance;

    private final CurrencyRateController database;
    private final HttpClient httpClient;
    private Map<String, Double> exchangeRates = new HashMap<>(); 

    public CurrencyHandler() {
        this.database = new CurrencyRateController();
        this.httpClient = HttpClient.newHttpClient();
        
        this.exchangeRates = fetchRatesForDate(LocalDate.now());
        this.exchangeRates.put("UAH", 1.0);
        // printAllRates();
    }

    public static CurrencyHandler getInstance() {
        if (instance == null) instance = new CurrencyHandler();
        return instance;
    }

    public double getExchangeRateForToday(String valcode) {
        return exchangeRates.getOrDefault(valcode, 0.0);
    }

    private Map<String, Double> fetchRatesForDate(LocalDate date) {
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
        } catch (Exception e) {
            e.printStackTrace();
        }
        return rates;
    }

    private Map<LocalDate, Double> parseRatesByDate(String json) {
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

    public Map<LocalDate, Double> getRatesFromDate(String valcode, LocalDate fromDate) {
        LocalDate today = LocalDate.now();
        if (!database.isDateCached(valcode, fromDate)) {
            Map<LocalDate, Double> fetchedRates = fetchRangeFromApi(valcode, fromDate, today);
            if (!fetchedRates.isEmpty()) database.saveRates(valcode, fetchedRates);
        }
        return database.loadRange(valcode, fromDate, today);
    }

    private Map<LocalDate, Double> fetchRangeFromApi(String valcode, LocalDate startDate, LocalDate endDate) {
        Map<LocalDate, Double> allRates = new LinkedHashMap<>();
        LocalDate current = startDate;

        while (!current.isAfter(endDate)) {
            String url = String.format(
                    "https://bank.gov.ua/NBUStatService/v1/statdirectory/exchange?valcode=%s&date=%s&json",
                    valcode,
                    current.format(API_OUT_FORMAT)
            );

            try {
                HttpRequest request = HttpRequest.newBuilder()
                        .uri(URI.create(url))
                        .GET()
                        .build();
                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                
                Map<LocalDate, Double> dayRate = parseRatesByDate(response.body());
                allRates.putAll(dayRate);
            } catch (Exception e) {
                e.printStackTrace();
            }
            
            current = current.plusDays(1);
        }
        
        return allRates;
    }

    public void printAllRates() {
        String sql = "SELECT valcode, rate_date, rate FROM currency_rates ORDER BY rate_date DESC";
        try (Connection conn = DriverManager.getConnection(DataBaseHandler.DB_URL);
             var stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            
            System.out.println("--- Содержимое таблицы currency_rates ---");
            boolean hasData = false;
            while (rs.next()) {
                hasData = true;
                String valcode = rs.getString("valcode");
                String date = rs.getString("rate_date");
                double rate = rs.getDouble("rate");
                System.out.printf("Валюта: %s | Дата: %s | Курс: %.4f%n", valcode, date, rate);
            }
            if (!hasData) {
                System.out.println("Таблица пуста!");
            }
            System.out.println("------------------------------------------");
            
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public List<Double> ConvertToUAH(Map<String, Double> currencyAmounts, LocalDate date) {
        return currencyAmounts.entrySet().stream()
            .mapToDouble(entry -> {
                double amount = entry.getValue();
                String code = entry.getKey();
                if ("UAH".equals(code)) return amount;
                var currencyHandler = CurrencyHandler.getInstance();
                Map<LocalDate, Double> ratesMap = currencyHandler.getRatesFromDate(code, LocalDate.now());
                double safeRate = 1.0;
                
                if (ratesMap != null) {
                    Double rate = ratesMap.get(date);
                    if (rate != null) safeRate = rate;
                    else if (!ratesMap.isEmpty()) safeRate = ratesMap.values().iterator().next();
                }
                return amount * safeRate;
            })
            .boxed()
            .collect(Collectors.toList());
    }
}