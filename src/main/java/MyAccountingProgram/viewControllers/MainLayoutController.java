package MyAccountingProgram.viewControllers;

import MyAccountingProgram.database.TransactionController;
import MyAccountingProgram.database.TransactionController.Transaction;
import MyAccountingProgram.handlers.AppContext;
import MyAccountingProgram.handlers.MathHandler;
import MyAccountingProgram.handlers.ResourcesHandler;
import MyAccountingProgram.handlers.ResourcesHandler.Loaded;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.chart.PieChart;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TabPane;
import javafx.scene.layout.AnchorPane;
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
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

public class MainLayoutController {

    private static final int GRID_COLUMNS = 3;
    private static final DateTimeFormatter MONTH_FORMAT = DateTimeFormatter.ofPattern("LLLL yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter MONTH_SHORT_FORMAT = DateTimeFormatter.ofPattern("LLL yyyy", Locale.ENGLISH);

    private final ResourcesHandler resources = ResourcesHandler.getInstance();
    private final TransactionController transactionController = AppContext.getInstance().transactions();

    private final Set<YearMonth> sessionMonths = new HashSet<>();
    private Set<YearMonth> dbMonths = Set.of();
    private YearMonth selectedMonth = YearMonth.now();
    private boolean updatingYearList;

    //#region FXML fields

    @FXML
    private TabPane tabPane;

    @FXML
    private Text monthTitle;

    @FXML
    private VBox transactionGroups;

    @FXML
    private GridPane transactionGrid;

    @FXML
    private Button prevButton;

    @FXML
    private ComboBox<Integer> yearList;

    @FXML
    private Button nextButton;

    @FXML
    private VBox pieChartsVBox;

    @FXML
    private PieChart incomePieChart;

    @FXML
    private PieChart lossPieChart;

    @FXML
    private PieChart allPieChart;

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
    private AnchorPane tabAnchorPane2;

    @FXML
    private GridPane chartsGrid;

    //#endregion FXML fields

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
    }

    private void setupListeners() {
        prevButton.setOnAction(event -> handlePreviousPeriod());
        nextButton.setOnAction(event -> handleNextPeriod());

        yearList.valueProperty().addListener((obs, oldYear, newYear) -> {
            if (updatingYearList || newYear == null || newYear == selectedMonth.getYear()) return;
            selectedMonth = selectedMonth.withYear(newYear);
            Platform.runLater(this::render);
        });
    }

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

    private void render() {
        dbMonths = transactionController.getMonthsWithTransactions();

        boolean exists = tableExists(selectedMonth);
        if (exists) sessionMonths.add(selectedMonth);

        monthTitle.setText(MONTH_FORMAT.format(selectedMonth));
        updateYearList();
        updateNavigationButtons();

        if (exists) buildMonthTable();
        else buildCreatePlaceholder();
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

    private void buildMonthTable() {
        LocalDate first = selectedMonth.atDay(1);
        LocalDate last = selectedMonth.atEndOfMonth();
        Map<LocalDate, List<Transaction>> byDay = transactionController.getTransactionsByPeriod(first, last)
                .stream().collect(Collectors.groupingBy(Transaction::date));
        List<CellViewController> cellViewControllers = new ArrayList<>();

        resetGrid();
        for (int day = 1; day <= selectedMonth.lengthOfMonth(); day++) {
            LocalDate date = selectedMonth.atDay(day);
            Loaded<CellViewController> cell = resources.loadWithController("/cell/CellView.fxml");
            if (cell == null) continue;

            cell.controller().setData(date, byDay.getOrDefault(date, List.of()),
                    () -> Platform.runLater(() -> openDay(date)));
            if (date.equals(LocalDate.now())) cell.controller().setColor("#fff7d6");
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

        for(CellViewController cvc : cellViewControllers) {
            double amount = cvc.getAmount();
            if (amount != 0) {

                Color color = amount > 0 ? Color.GREEN : Color.RED;
                color.interpolate(Color.WHITE, amount / amount > 0 ? max : min);
                cvc.setColor(MathHandler.colorToHex(color));
            }   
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

    private void openDay(LocalDate date) {
        Loaded<CellEditController> loaded = resources.loadWithController("/cell/CellEdit.fxml");
        if (loaded == null) return;
        loaded.controller().setDate(date);
        resources.showModal("Transactions " + date, loaded.root(), transactionGrid.getScene().getWindow());
        render();
    }
}
