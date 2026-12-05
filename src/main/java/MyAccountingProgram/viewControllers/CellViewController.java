package MyAccountingProgram.viewControllers;

import MyAccountingProgram.database.TransactionController.Transaction;
import MyAccountingProgram.handlers.ResourcesHandler;
import MyAccountingProgram.handlers.ResourcesHandler.Loaded;
import javafx.fxml.FXML;
import javafx.scene.Cursor;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

public class CellViewController {
    private static final DateTimeFormatter DAY_FORMAT = DateTimeFormatter.ofPattern("dd.MM EEE", Locale.ENGLISH);
    private static final String BASE_STYLE = "-fx-border-color: #c8c8c8; -fx-padding: 4;";
    private double amount;

    @FXML
    private VBox cellRoot;

    @FXML
    private VBox transactionsBox;

    @FXML
    private Text dayText;

    @FXML
    private Text amountText;


    @FXML
    public void initialize() {
        cellRoot.setMinHeight(70.0);
        cellRoot.setCursor(Cursor.HAND);
    }

    public void setData(LocalDate date, List<Transaction> transactions, Runnable onClick) {
        dayText.setText(DAY_FORMAT.format(date));
        amount = 0; 
        transactionsBox.getChildren().clear();
        for (Transaction transaction : transactions) {
            Loaded<TransactionViewController> item =
                    ResourcesHandler.getInstance().loadWithController("/cell/transaction/TransactionView.fxml");
            if (item == null) continue;
            item.controller().setData(transaction);
            transactionsBox.getChildren().add(item.root());
            amount += transaction.amount();
        }
        amountText.setText("Total: " + Double.toString(amount));
        cellRoot.setOnMouseClicked(event -> {
            if (onClick != null) onClick.run();
        });
    }

    public double getAmount() {
        return amount;
    } 

    public void setColor(String hexColor) {
        cellRoot.setStyle(BASE_STYLE + String.format(" -fx-background-color: %s", hexColor));
    }
}