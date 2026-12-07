package MyAccountingProgram.viewControllers;

import MyAccountingProgram.database.TransactionController;
import MyAccountingProgram.database.TransactionController.Transaction;
import MyAccountingProgram.database.TransactionController.TransactionType;
import MyAccountingProgram.handlers.AppContext;
import MyAccountingProgram.handlers.CurrencyHandler;
import MyAccountingProgram.handlers.FFHelper;
import MyAccountingProgram.handlers.ResourcesHandler;
import MyAccountingProgram.handlers.ResourcesHandler.Loaded;
import MyAccountingProgram.viewControllers.cell.CellEditController;
import MyAccountingProgram.viewControllers.cell.CellViewController;
import MyAccountingProgram.viewControllers.prefabs.LineChartController;
import MyAccountingProgram.viewControllers.prefabs.PieChartController;
import MyAccountingProgram.viewControllers.prefabs.PieChartController.InnerPieChartController;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.chart.PieChart;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TabPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Text;

import java.time.LocalDate;
import java.time.Year;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;

public class MainViewController {
    //#region Fields

    private static final int GRID_COLUMNS = 3;
    private static final DateTimeFormatter MONTH_FORMAT = DateTimeFormatter.ofPattern("LLLL yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter MONTH_SHORT_FORMAT = DateTimeFormatter.ofPattern("LLL yyyy", Locale.ENGLISH);
    private static final String ALL_CURRENCIES = "All";

    private record Summary(Map<String, Double> groups, double income, double loss) {}
    private enum TimePeriod {
        ALL("All") {
            @Override
            public LocalDate getStartDate() {
                return LocalDate.MIN;
            }
        },
        FIVE_YEARS("5 years") {
            @Override
            public LocalDate getStartDate() {
                return LocalDate.now().minusYears(5);
            }
        },
        ONE_YEAR("1 year") {
            @Override
            public LocalDate getStartDate() {
                return LocalDate.now().minusYears(1);
            }
        },
        SIX_MONTHS("6 months") {
            @Override
            public LocalDate getStartDate() {
                return LocalDate.now().minusMonths(6);
            }
        };

        private final String displayName;

        TimePeriod(String displayName) {
            this.displayName = displayName;
        }

        public String getDisplayName() {
            return displayName;
        }

        public abstract LocalDate getStartDate();

        @Override
        public String toString() {
            return displayName;
        }
    }
    
    private final CurrencyHandler currencyHandler = CurrencyHandler.getInstance();
    private final ResourcesHandler resources = ResourcesHandler.getInstance();
    private final TransactionController transactionController = AppContext.getInstance().transactions();
    private final Set<YearMonth> sessionMonths = new HashSet<>();

    private String selectedRateCurrency = "USD";
    private TimePeriod selectedTimePeriod = TimePeriod.SIX_MONTHS;
    private Set<YearMonth> dbMonths = Set.of();
    private YearMonth selectedMonth = YearMonth.now();
    private boolean updatingYearList;

    private String selectedCurrency = ALL_CURRENCIES;
    private String selectedCurrency2 = ALL_CURRENCIES;
    private boolean updatingPeriodList;
    private boolean updatingCurrencyList;

    private PieChartController incomePie;
    private PieChartController lossPie;
    private PieChartController allPie;

    private LineChartController incomeLineChart;
    private LineChartController lossLineChart;
    private LineChartController totalLineChart;
    private LineChartController exchangeRateLineChart;

    //#region FXML UI Fields

    @FXML
    private TabPane tabPane;

    @FXML
    private Text monthTitle;

    @FXML
    private GridPane transactionGroupsGrid;

    @FXML
    private GridPane transactionGrid;

    @FXML
    private Button prevButton;

    @FXML
    private ComboBox<Integer> yearList;

    @FXML
    private ComboBox<String> currencyList1;

    @FXML
    private Button nextButton;

    @FXML
    private VBox pieChartsVBox;

    @FXML
    private Text incomeValue;

    @FXML
    private Text lossValue;

    @FXML
    private Text percValue;

    @FXML
    private Text totalValue;

    @FXML
    private Text incomePerc;

    @FXML
    private Text lossPerc;

    @FXML
    private Text percPerc;

    @FXML
    private Text totalPerc;

    @FXML
    private GridPane chartsGrid;

    @FXML
    private ComboBox<TimePeriod> periodList;

    @FXML
    private ComboBox<String> currencyList2;

    @FXML
    private Text incomeValue2;

    @FXML
    private Text lossValue2;

    @FXML
    private Text percValue2;

    @FXML
    private Text totalValue2;

    //#endregion FXML UI Fields

    //#endregion Fields

    //#region Initialization

    @FXML
    public void initialize() {
        setupComponents();
        setupListeners();
        render();
    }

    private void setupComponents() {
        incomeValue.setText("0.00");
        lossValue.setText("0.00");
        percValue.setText("0.00");
        totalValue.setText("0.00");

        incomePerc.setText("0%");
        lossPerc.setText("0%");
        percPerc.setText("0%");
        totalPerc.setText("0%");

        incomePie = createPie();
        lossPie = createPie();
        allPie = createPie();
        loadAndAttachLineCharts();
    }

    private PieChartController createPie() {
        PieChart chart = new PieChart();
        chart.setMinHeight(120.0);
        VBox.setVgrow(chart, Priority.ALWAYS);
        pieChartsVBox.getChildren().add(chart);

        PieChartController controller = new PieChartController();
        controller.bind(chart);
        return controller;
    }

    private void setupListeners() {
        prevButton.setOnAction(event -> handlePreviousPeriod());
        nextButton.setOnAction(event -> handleNextPeriod());

        yearList.valueProperty().addListener((obs, oldYear, newYear) -> {
            if (updatingYearList || newYear == null || newYear == selectedMonth.getYear()) return;
            selectedMonth = selectedMonth.withYear(newYear);
            Platform.runLater(this::render);
        });

        currencyList1.valueProperty().addListener((obs, oldCurrency, newCurrency) -> {
            if (updatingCurrencyList || newCurrency == null || newCurrency.equals(selectedCurrency)) return;
            selectedCurrency = newCurrency;
            Platform.runLater(this::render);
        });

        // Отдельный лисенер для второй вкладки, не затрагивающий первую вкладку
        currencyList2.valueProperty().addListener((obs, oldCurrency, newCurrency) -> {
            if (updatingCurrencyList || newCurrency == null || newCurrency.equals(selectedCurrency2)) return;
            selectedCurrency2 = newCurrency;
            Platform.runLater(this::render);
        });

        tabPane.getSelectionModel().selectedItemProperty().addListener((obs, oldTab, newTab) -> {
            Platform.runLater(this::render);
        });

        periodList.valueProperty().addListener((obs, oldPeriod, newPeriod) -> {
            if (updatingPeriodList || newPeriod == null || newPeriod.equals(selectedTimePeriod)) return;
            selectedTimePeriod = newPeriod;
            Platform.runLater(this::render);
        });
    }

    private void loadAndAttachLineCharts(){
        Loaded<LineChartController> incomeLoaded = resources.loadWithController("/prefabs/LineChartView.fxml");
        Loaded<LineChartController> lossLoaded = resources.loadWithController("/prefabs/LineChartView.fxml");
        Loaded<LineChartController> totalLoaded = resources.loadWithController("/prefabs/LineChartView.fxml");
        Loaded<LineChartController> rateLoaded = resources.loadWithController("/prefabs/LineChartView.fxml");

        if (incomeLoaded != null) {
            incomeLineChart = incomeLoaded.controller();
            chartsGrid.add(incomeLoaded.root(), 0, 0);
        }
        if (lossLoaded != null) {
            lossLineChart = lossLoaded.controller();
            chartsGrid.add(lossLoaded.root(), 0, 1);
        }
        if (totalLoaded != null) {
            totalLineChart = totalLoaded.controller();
            chartsGrid.add(totalLoaded.root(), 1, 0);
        }
        if (rateLoaded != null) {
            exchangeRateLineChart = rateLoaded.controller();
            chartsGrid.add(rateLoaded.root(), 1, 1);

            List<String> availableCurrencies = transactionController.getAvailableCurrencies();
            if (availableCurrencies.isEmpty()) availableCurrencies = List.of("USD", "EUR");
            
            // Настройка собственного селектора валюты для графика курса (не трогает общие фильтры)
            exchangeRateLineChart.setupCurrencySelector(availableCurrencies, selectedRateCurrency, () -> {
                selectedRateCurrency = exchangeRateLineChart.getSelectedRateCurrency();
                updateExchangeRateChartOnly(); // Обновляем только график курса
            });
        }
    }

    //#endregion Initialization

    //#region Navigation & Period Control

    private void handlePreviousPeriod() {
        goToMonth(selectedMonth.minusMonths(1));
    }

    private void handleNextPeriod() {
        goToMonth(selectedMonth.plusMonths(1));
    }

    private void goToMonth(YearMonth month) {
        if (!tableExists(month)) sessionMonths.add(month);
        selectedMonth = month;
        render();
    }

    private boolean tableExists(YearMonth month) {
        return sessionMonths.contains(month) || dbMonths.contains(month);
    }

    private void updateNavigationButtons() {
        YearMonth previous = selectedMonth.minusMonths(1);
        YearMonth next = selectedMonth.plusMonths(1);

        prevButton.setText(tableExists(previous)
                ? "< " + MONTH_SHORT_FORMAT.format(previous)
                : "+ Create " + MONTH_SHORT_FORMAT.format(previous));
        nextButton.setText(tableExists(next)
                ? MONTH_SHORT_FORMAT.format(next) + " >"
                : "+ Create " + MONTH_SHORT_FORMAT.format(next));
    }

    private void updateYearList() {
        TreeSet<Integer> years = new TreeSet<>();
        years.add(Year.now().getValue());
        years.add(selectedMonth.getYear());
        dbMonths.forEach(month -> years.add(month.getYear()));
        sessionMonths.forEach(month -> years.add(month.getYear()));

        updatingYearList = true;
        try {
            yearList.getItems().setAll(years);
            yearList.setValue(selectedMonth.getYear());
        } finally {
            updatingYearList = false;
        }
    }

    private void updateCurrencyList(ComboBox<String> source, String currentSelection) {
        LinkedHashSet<String> items = new LinkedHashSet<>();
        items.add(ALL_CURRENCIES);
        items.addAll(transactionController.getAvailableCurrencies());

        updatingCurrencyList = true;
        try {
            source.getItems().setAll(items);
            source.setValue(currentSelection);
        } finally {
            updatingCurrencyList = false;
        }
    }

    private void updateLineChartsPeriodList() {
        LinkedHashSet<TimePeriod> items = new LinkedHashSet<>();
        items.addAll(List.of(TimePeriod.values()));

        updatingPeriodList = true;
        try {
            periodList.getItems().setAll(items);
            periodList.setValue(selectedTimePeriod);
        } finally {
            updatingPeriodList = false;
        }
    }

    private List<Transaction> getMonthTransactions(YearMonth month) {
        String currencyFilter = ALL_CURRENCIES.equals(selectedCurrency) ? null : selectedCurrency;
        return transactionController.getTransactionsByPeriod(month.atDay(1), month.atEndOfMonth())
                .stream().filter(t -> currencyFilter == null || currencyFilter.equalsIgnoreCase(t.valcode())).toList();
    }

    private String getDisplayCurrency() {
        return ALL_CURRENCIES.equals(selectedCurrency) ? "UAH" : selectedCurrency;
    }

    private String getDisplayCurrency2() {
        return ALL_CURRENCIES.equals(selectedCurrency2) ? "UAH" : selectedCurrency2;
    }

    //#endregion Navigation & Period Control

    //#region Table & UI Builders

    private void render() {
        dbMonths = transactionController.getMonthsWithTransactions();

        int activeTab = tabPane != null ? tabPane.getSelectionModel().getSelectedIndex() : 0;

        if (activeTab == 1) {
            updateLineChartsPeriodList();
            updateCurrencyList(currencyList2, selectedCurrency2);
            updateTotalViewAndCharts();
        }
        else {
            boolean exists = tableExists(selectedMonth);
            if (exists) sessionMonths.add(selectedMonth);

            List<Transaction> monthTransactions = getMonthTransactions(selectedMonth);
            Summary summary = summarize(monthTransactions);
            Summary previousSummary = summarize(getMonthTransactions(selectedMonth.minusMonths(1)));

            monthTitle.setText(MONTH_FORMAT.format(selectedMonth));
            updateYearList();
            updateCurrencyList(currencyList1, selectedCurrency);
            updateNavigationButtons();
            if (exists) buildMonthTable(monthTransactions);
            else buildCreatePlaceholder();
            buildTransactionsGroup(summary);
            updatePies(summary);
            updateResults(summary, previousSummary);
        }
    }

    private void buildMonthTable(List<Transaction> monthTransactions) {
        Map<LocalDate, List<Transaction>> byDay = monthTransactions.stream()
                .collect(Collectors.groupingBy(Transaction::date));
        List<CellViewController> cellViewControllers = new ArrayList<>();

        resetGrid();
        for (int day = 1; day <= selectedMonth.lengthOfMonth(); day++) {
            LocalDate date = selectedMonth.atDay(day);
            Loaded<CellViewController> cell = resources.loadWithController("/cell/CellView.fxml");
            if (cell == null) continue;

            cell.controller().setData(date, byDay.getOrDefault(date, List.of()),
                    () -> Platform.runLater(() -> openDay(date)));
            if (date.equals(LocalDate.now())) cell.controller().setBackgroundColor("#fff7d6");
            int index = day - 1;
            transactionGrid.add(cell.root(), index % GRID_COLUMNS, index / GRID_COLUMNS);
            cellViewControllers.add(cell.controller());
        }

        double min = 0, max = 0;
        for (CellViewController cvc : cellViewControllers) {
            double amount = cvc.getAmount();
            if (min > amount) min = amount;
            if (max < amount) max = amount;
        }

        for (CellViewController cvc : cellViewControllers) {
            double amount = cvc.getAmount();
            if (amount == 0) continue;
            cvc.setBackgroundColor(FFHelper.gradientColorHex(min, max, amount));
        }
    }

    private void buildCreatePlaceholder() {
        resetGrid();

        Text message = new Text("There is no transactions table for " + MONTH_FORMAT.format(selectedMonth) + " yet.");
        Button createButton = new Button("Create table for " + MONTH_FORMAT.format(selectedMonth)
                + " (" + selectedMonth.lengthOfMonth() + " days)");
        createButton.setOnAction(event -> goToMonth(selectedMonth));

        VBox box = new VBox(10.0, message, createButton);
        box.setAlignment(Pos.CENTER);
        box.setPadding(new Insets(40.0, 0.0, 40.0, 0.0));
        transactionGrid.add(box, 0, 0, GRID_COLUMNS, 1);
    }

    private void buildTransactionsGroup(Summary summary) {
        transactionGroupsGrid.getChildren().clear();
        transactionGroupsGrid.getColumnConstraints().clear();
        transactionGroupsGrid.getRowConstraints().clear();

        double[] columnWidths = {50.0, 30.0, 20.0};
        for (double width : columnWidths) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(width);
            column.setHgrow(Priority.ALWAYS);
            transactionGroupsGrid.getColumnConstraints().add(column);
        }

        addGroupRow(0, new String[]{"Type", "Amount", "Ratio"}, null, true);
        if (summary.groups().isEmpty()) return;

        double min = 0, max = 0, totalAbs = 0;
        for (double amount : summary.groups().values()) {
            if (min > amount) min = amount;
            if (max < amount) max = amount;
            totalAbs += Math.abs(amount);
        }

        String currency = getDisplayCurrency();
        int row = 1;
        for (Map.Entry<String, Double> entry : summary.groups().entrySet()) {
            double amount = entry.getValue();
            double ratio = totalAbs == 0 ? 0 : Math.abs(amount) / totalAbs * 100.0;

            addGroupRow(row++, new String[]{
                    entry.getKey(),
                    String.format(Locale.ROOT, "%+.2f %s", amount, currency),
                    String.format(Locale.ROOT, "%.1f%%", ratio)
            }, FFHelper.gradientColorHex(min, max, amount), false);
        }
    }

    private void addGroupRow(int row, String[] values, String backgroundHex, boolean bold) {
        for (int column = 0; column < values.length; column++) {
            Text text = new Text(values[column]);
            if (bold) text.setStyle("-fx-font-weight: bold;");

            StackPane cell = new StackPane(text);
            cell.setAlignment(Pos.CENTER_LEFT);
            cell.setPadding(new Insets(6.0));
            cell.setMaxWidth(Double.MAX_VALUE);
            if (backgroundHex != null) cell.setStyle("-fx-background-color: " + backgroundHex + ";");

            transactionGroupsGrid.add(cell, column, row);
        }
    }

    private void resetGrid() {
        transactionGrid.getChildren().clear();
        transactionGrid.getColumnConstraints().clear();
        transactionGrid.getRowConstraints().clear();
        for (int i = 0; i < GRID_COLUMNS; i++) {
            ColumnConstraints column = new ColumnConstraints();
            column.setPercentWidth(100.0 / GRID_COLUMNS);
            column.setHgrow(Priority.ALWAYS);
            transactionGrid.getColumnConstraints().add(column);
        }
    }

    //#endregion Table & UI Builders

    //#region Pie charts Management

    private void updatePies(Summary summary) {
        List<InnerPieChartController> income = new ArrayList<>();
        List<InnerPieChartController> loss = new ArrayList<>();

        for (Map.Entry<String, Double> entry : summary.groups().entrySet()) {
            double amount = entry.getValue();
            if (amount > 0) income.add(new InnerPieChartController(entry.getKey(), amount, colorFor(entry.getKey())));
            else if (amount < 0) loss.add(new InnerPieChartController(entry.getKey(), -amount, colorFor(entry.getKey())));
        }

        incomePie.setData(income, "INCOME");
        lossPie.setData(loss, "LOSS");
        allPie.setData(List.of(
                new InnerPieChartController("Income", summary.income(), Color.web("#4caf50")),
                new InnerPieChartController("Loss", summary.loss(), Color.web("#f44336"))), "TOTAL");
    }

    private static Color colorFor(String name) {
        return Color.hsb(Math.floorMod(name.hashCode(), 360), 0.55, 0.9);
    }

    //#endregion Charts Management

    //#region Financial metrics visualisation

    private Summary summarize(List<Transaction> transactions) {
        Map<String, Double> groups = new LinkedHashMap<>();
        double income = 0, loss = 0;

        for (Transaction t : transactions) {
            double amount = toDisplayAmount(t);
            boolean isIncome = t.type() == TransactionType.INCOME;
            if (isIncome) income += amount;
            else loss += amount;

            String key = t.description() == null || t.description().isBlank() ? t.type().name() : t.description();
            groups.merge(key, isIncome ? amount : -amount, Double::sum);
        }
        return new Summary(groups, income, loss);
    }

    private double toDisplayAmount(Transaction t) {
        String currencyFilter = ALL_CURRENCIES.equals(selectedCurrency) ? null : selectedCurrency;
        if (currencyFilter != null || "UAH".equalsIgnoreCase(t.valcode())) return t.amount();
        return currencyHandler.ConvertToUAH(Map.of(t.valcode(), t.amount()), t.date())
                .stream().mapToDouble(Double::doubleValue).sum();
    }

    public static Double expenseShare(Summary summary) {
        if (summary.income() == 0) return summary.loss() == 0 ? 0.0 : null;
        return summary.loss() / summary.income() * 100.0;
    }

    private void updateResults(Summary current, Summary previous) {
        String currency = getDisplayCurrency();

        double income = current.income();
        double loss = -current.loss();
        double total = income + loss;
        Double share = expenseShare(current);

        double prevIncome = previous.income();
        double prevLoss = -previous.loss();
        double prevTotal = prevIncome + prevLoss;
        Double prevShare = expenseShare(previous);

        showResult(incomeValue, incomePerc, "Income", FFHelper.formatMoney(income, currency),
                income, FFHelper.relativeChange(income, prevIncome), false);
        showResult(lossValue, lossPerc, "Loss", FFHelper.formatMoney(loss, currency),
                loss, FFHelper.relativeChange(loss, prevLoss), false);
        showResult(percValue, percPerc, "Loss/Income", share == null ? "n/a" : String.format(Locale.ROOT, "%.1f%%", share),
                share, FFHelper.relativeChange(share, prevShare), true);
        showResult(totalValue, totalPerc, "Total", FFHelper.formatMoney(total, currency),
                total, FFHelper.relativeChange(total, prevTotal), false);
    }

    private void showResult(Text valueText, Text changeText, String caption, String formattedValue, 
        Double value, Double change, boolean isInverseColor) {
        valueText.setText(caption + ": " + formattedValue);
        valueText.setFill(FFHelper.signColor(isInverseColor ? -value : value));

        changeText.setText(change == null ? "n/a" : String.format(Locale.ROOT, "%+.1f%%", change));
        changeText.setFill(FFHelper.signColor(isInverseColor ? -value : value));
    }

    private void updateExchangeRateChartOnly() {
        if (exchangeRateLineChart == null) return;
        var period = periodList != null && periodList.getValue() != null ? periodList.getValue() : selectedTimePeriod;
        var exchangeRates = currencyHandler.getRatesFromDate(selectedRateCurrency, period.getStartDate());
        exchangeRateLineChart.setData(String.format("EXCHANGE RATE (%s)", selectedRateCurrency), exchangeRates, Color.GREEN);
        exchangeRateLineChart.setSumValueText(String.format("Current: %,.2f", currencyHandler.getExchangeRateForToday(selectedRateCurrency)));
    }

    private void updateTotalViewAndCharts() {
        var currentPeriod = periodList.getValue();
        if (currentPeriod == null) currentPeriod = selectedTimePeriod;

        String currency = getDisplayCurrency2();
        String currencyFilter = ALL_CURRENCIES.equals(selectedCurrency2) ? null : selectedCurrency2;
        
        var transactions = transactionController.getTransactionsByPeriod(currentPeriod.getStartDate(), LocalDate.now())
            .stream().filter(t -> currencyFilter == null || currencyFilter.equalsIgnoreCase(t.valcode())).toList();        

        Map<LocalDate, Double> incomes = new TreeMap<>();
        Map<LocalDate, Double> losses = new TreeMap<>();
        Map<LocalDate, Double> totals = new TreeMap<>();

        for (var t : transactions) {
            double convertedAmount = t.amount();
            if ("UAH".equalsIgnoreCase(currency) && !"UAH".equalsIgnoreCase(t.valcode())) {
                List<Double> converted = currencyHandler.ConvertToUAH(Map.of(t.valcode(), t.amount()), t.date());
                if (!converted.isEmpty()) convertedAmount = converted.get(0);
            }
            
            if (t.type() == TransactionType.INCOME) incomes.merge(t.date(), convertedAmount, Double::sum);
            else losses.merge(t.date(), convertedAmount, Double::sum);
        }

        Set<LocalDate> allDates = new TreeSet<>();
        allDates.addAll(incomes.keySet());
        allDates.addAll(losses.keySet());

        for (LocalDate date : allDates) {
            double income = incomes.getOrDefault(date, 0.0);
            double loss = losses.getOrDefault(date, 0.0);
            totals.put(date, income - loss);
        }

        incomeLineChart.setData(String.format("INCOME (%s)", currency), incomes, Color.GREEN);
        incomeLineChart.setSumValueText("Total: " + FFHelper.formatMoney(incomeLineChart.getSumValue(), currency));

        lossLineChart.setData(String.format("LOSS (%s)", currency), losses, Color.RED);
        lossLineChart.setSumValueText("Total: " + FFHelper.formatMoney(-lossLineChart.getSumValue(), currency));
        lossLineChart.setSumTextColor(FFHelper.signColor(-lossLineChart.getSumValue()));

        totalLineChart.setData(String.format("TOTAL (%s)", currency), totals, Color.GREEN);
        totalLineChart.setSumValueText("Total: " + FFHelper.formatMoney(totalLineChart.getSumValue(), currency));

        updateExchangeRateChartOnly();

        int activeDays = Math.max(1, (int) transactions.stream().map(Transaction::date).distinct().count());
        double totalIncomeSum = incomes.values().stream().mapToDouble(Double::doubleValue).sum();
        double totalLossSum = losses.values().stream().mapToDouble(Double::doubleValue).sum();
        double netProfitSum = totalIncomeSum - totalLossSum;

        double avgIncome = totalIncomeSum / activeDays;
        double avgLoss = totalLossSum / activeDays;
        double avgNetProfit = netProfitSum / activeDays;
        double avgShare = totalIncomeSum == 0 ? (totalLossSum == 0 ? 0.0 : 100.0) : (totalLossSum / totalIncomeSum * 100.0);

        incomeValue2.setText("Avg Income: " + FFHelper.formatMoney(avgIncome, currency));
        incomeValue2.setFill(FFHelper.signColor(avgIncome));

        lossValue2.setText("Avg Loss: " + FFHelper.formatMoney(avgLoss, currency));
        lossValue2.setFill(FFHelper.signColor(-avgLoss));

        percValue2.setText(String.format(Locale.ROOT, "Avg Loss/Income: %.1f%%", avgShare));
        
        totalValue2.setText("Avg Net Profit: " + FFHelper.formatMoney(avgNetProfit, currency));
        totalValue2.setFill(FFHelper.signColor(avgNetProfit));
    }

    //#endregion Financial & Metrics Calculations

    //#region Event Handlers & Helpers

    private void openDay(LocalDate date) {
        Loaded<CellEditController> loaded = resources.loadWithController("/cell/CellEdit.fxml");
        if (loaded == null) return;
        loaded.controller().setDate(date);
        resources.showModal("Transactions " + date, loaded.root(), transactionGrid.getScene().getWindow());
        render();
    }

    //#endregion Event Handlers & Helpers
}