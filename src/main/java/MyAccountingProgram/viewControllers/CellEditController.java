package MyAccountingProgram.viewControllers;

import MyAccountingProgram.database.TransactionController;
import MyAccountingProgram.database.TransactionController.Transaction;
import MyAccountingProgram.database.TransactionController.TransactionType;
import MyAccountingProgram.handlers.AppContext;
import MyAccountingProgram.handlers.ResourcesHandler;
import MyAccountingProgram.handlers.ResourcesHandler.Loaded;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.Toggle;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.text.Text;
import javafx.stage.Window;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;

public class CellEditController {

    private final ResourcesHandler resources = ResourcesHandler.getInstance();
    private final TransactionController transactionController = AppContext.getInstance().transactions();

    @FXML
    private Text titleText;

    @FXML
    private GridPane transactionsGrid;

    @FXML
    private Button addTransactionButton;

    @FXML
    private Button removeTransactionButton;

    @FXML
    private Button addTypeButton;

    @FXML
    private Button removeTypeButton;

    private LocalDate date = LocalDate.now();
    private ToggleGroup selectionGroup = new ToggleGroup();

    @FXML
    public void initialize() {
        ColumnConstraints categoryColumn = new ColumnConstraints();
        categoryColumn.setPercentWidth(65.0);
        ColumnConstraints amountColumn = new ColumnConstraints();
        amountColumn.setPercentWidth(35.0);
        transactionsGrid.getColumnConstraints().setAll(categoryColumn, amountColumn);
        transactionsGrid.getRowConstraints().clear();
        transactionsGrid.setVgap(6.0);

        addTransactionButton.setOnAction(event -> openAddTransaction());
        removeTransactionButton.setOnAction(event -> removeSelectedTransaction());
        addTypeButton.setOnAction(event -> openDialog("/cell/type/EditType.fxml", "Add type"));
        removeTypeButton.setOnAction(event -> openDialog("/cell/type/RemoveType.fxml", "Remove type"));

        refresh();
    }

    public void setDate(LocalDate date) {
        this.date = date;
        refresh();
    }

    private void refresh() {
        titleText.setText("Transactions for " + date);
        transactionsGrid.getChildren().clear();
        selectionGroup = new ToggleGroup();
        selectionGroup.selectedToggleProperty().addListener((obs, oldValue, newValue) ->
                removeTransactionButton.setDisable(newValue == null));
        removeTransactionButton.setDisable(true);

        List<Transaction> transactions = transactionController.getTransactionsByPeriod(date, date);
        if (transactions.isEmpty()) {
            transactionsGrid.add(new Label("No transactions for this day yet."), 0, 0, 2, 1);
            return;
        }

        int row = 0;
        for (Transaction transaction : transactions) {
            String category = transaction.description() == null || transaction.description().isBlank()
                    ? transaction.type().name() : transaction.description();
            RadioButton radio = new RadioButton(category);
            radio.setToggleGroup(selectionGroup);
            radio.setUserData(transaction);

            String sign = transaction.type() == TransactionType.INCOME ? "+" : "-";
            Label amount = new Label(String.format(Locale.ROOT, "%s%.2f %s", sign, transaction.amount(), transaction.valcode()));

            transactionsGrid.add(radio, 0, row);
            transactionsGrid.add(amount, 1, row);
            row++;
        }
    }

    private void removeSelectedTransaction() {
        Toggle selected = selectionGroup.getSelectedToggle();
        if (selected == null) return;
        Transaction transaction = (Transaction) selected.getUserData();
        transactionController.deleteTransaction(transaction.id());
        refresh();
    }

    private void openAddTransaction() {
        Loaded<EditTransactionController> loaded = resources.loadWithController("/cell/transaction/EditTransaction.fxml");
        if (loaded == null) return;
        loaded.controller().setDate(date);
        resources.showModal("Add transaction", loaded.root(), ownerWindow());
        refresh();
    }

    private void openDialog(String fxml, String title) {
        Loaded<Object> loaded = resources.loadWithController(fxml);
        if (loaded == null) return;
        resources.showModal(title, loaded.root(), ownerWindow());
    }

    private Window ownerWindow() {
        return transactionsGrid.getScene() == null ? null : transactionsGrid.getScene().getWindow();
    }
}
