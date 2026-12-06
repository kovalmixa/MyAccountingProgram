package MyAccountingProgram.viewControllers.cell;

import MyAccountingProgram.database.TransactionController;
import MyAccountingProgram.database.TransactionController.Transaction;
import MyAccountingProgram.database.TransactionController.TransactionType;
import MyAccountingProgram.handlers.AppContext;
import MyAccountingProgram.handlers.FFHelper;
import MyAccountingProgram.handlers.ResourcesHandler;
import MyAccountingProgram.handlers.ResourcesHandler.Loaded;
import MyAccountingProgram.viewControllers.cell.transaction.TransactionEditController;
import MyAccountingProgram.viewControllers.cell.transaction.TransactionViewController;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.Toggle;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Text;
import javafx.stage.Window;

import java.time.LocalDate;
import java.util.List;
public class CellEditController {
    private final ResourcesHandler resources = ResourcesHandler.getInstance();
    private final TransactionController transactionController = AppContext.getInstance().transactions();
    
    @FXML
    private Text titleText;

    @FXML
    private VBox transactionsVBox;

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
    private String addTransactionText;

    @FXML
    public void initialize() {
        ColumnConstraints categoryColumn = new ColumnConstraints();
        categoryColumn.setPercentWidth(65.0);
        ColumnConstraints amountColumn = new ColumnConstraints();
        amountColumn.setPercentWidth(35.0);

        addTransactionText = addTransactionButton.getText();
        addTransactionButton.setOnAction(event -> openAddTransaction());
        removeTransactionButton.setOnAction(event -> removeSelectedTransaction());
        addTypeButton.setOnAction(event -> openDialog("/cell/type/TypeEdit.fxml", "Add type"));
        removeTypeButton.setOnAction(event -> openDialog("/cell/type/TypeRemoveEdit.fxml", "Remove type"));

        refresh();
    }

    public void setDate(LocalDate date) {
        this.date = date;
        refresh();
    }

    private void refresh() {
        titleText.setText("Transactions for " + date);
        transactionsVBox.getChildren().clear();
        selectionGroup = new ToggleGroup();
        addTransactionButton.setText(addTransactionText);
        selectionGroup.selectedToggleProperty().addListener((obs, oldValue, newValue) -> {
            removeTransactionButton.setDisable(newValue == null);
            addTransactionButton.setText(newValue == null ? addTransactionText : "Edit transaction");
        });
        removeTransactionButton.setDisable(true);

        List<Transaction> transactions = transactionController.getTransactionsByPeriod(date, date);
        if (transactions.isEmpty()) {
            transactionsVBox.getChildren().add(new Label("No transactions for this day yet."));
            return;
        }

        double min = 0, max = 0;
        for (Transaction transaction : transactions) {
            double amount = transaction.amount();
            if (min > amount) min = amount;
            if (max < amount) max = amount;
        }

        for (var transaction : transactions) {
            Color base = transaction.type() == TransactionType.INCOME ? Color.GREEN : Color.RED;
            String hex = FFHelper.colorToHex(Color.WHITE.interpolate(base, 0.3));
            
            Loaded<TransactionViewController> transactionView =
                ResourcesHandler.getInstance().loadWithController("/cell/transaction/TransactionView.fxml");
            if (transactionView == null) continue;

            if (transactionView.root() instanceof javafx.scene.layout.Pane pane) {
                RadioButton radio = new RadioButton();
                radio.setToggleGroup(selectionGroup);
                radio.setUserData(transaction);
                pane.getChildren().add(0, radio);
                transactionView.controller().setSelectionAction(() -> radio.setSelected(true));
            }

            transactionView.controller().setBackgroundColor(hex);
            transactionView.controller().setData(transaction);
            transactionsVBox.getChildren().add(transactionView.root());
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
        Loaded<TransactionEditController> loaded = resources.loadWithController("/cell/transaction/TransactionEdit.fxml");
        if (loaded == null) return;
        Toggle selected = selectionGroup.getSelectedToggle();
        Transaction transaction = selected == null ? null : (Transaction) selected.getUserData();
        loaded.controller().setData(date, transaction);
        resources.showModal(transaction == null ? "Add transaction" : "Edit transaction", loaded.root(), ownerWindow());
        refresh();
    }

    private void openDialog(String fxml, String title) {
        Loaded<Object> loaded = resources.loadWithController(fxml);
        if (loaded == null) return;
        resources.showModal(title, loaded.root(), ownerWindow());
    }

    private Window ownerWindow() {
        return transactionsVBox.getScene() == null ? null : transactionsVBox.getScene().getWindow();
    }
}
