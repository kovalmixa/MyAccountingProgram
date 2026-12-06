package MyAccountingProgram.viewControllers.cell;

import MyAccountingProgram.database.TransactionController.Transaction;
import MyAccountingProgram.database.TransactionController.TransactionType;
import MyAccountingProgram.handlers.CurrencyHandler;
import MyAccountingProgram.handlers.ResourcesHandler;
import MyAccountingProgram.handlers.ResourcesHandler.Loaded;
import MyAccountingProgram.viewControllers.cell.transaction.TransactionViewController;
import javafx.fxml.FXML;
import javafx.scene.Cursor;
import javafx.scene.layout.VBox;
import javafx.scene.text.Text;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class CellViewController {
    private static final DateTimeFormatter DAY_FORMAT = DateTimeFormatter.ofPattern("dd.MM EEE", Locale.ENGLISH);
    private static final String BASE_STYLE = "-fx-padding: 4;";
    private Map<String, Double> currencyAmounts = new HashMap<>(); 
    private Double total;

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
        currencyAmounts.clear();
        transactionsBox.getChildren().clear();
        for (Transaction transaction : transactions) {
            Loaded<TransactionViewController> item =
                    ResourcesHandler.getInstance().loadWithController("/cell/transaction/TransactionView.fxml");
            if (item == null) continue;
            item.controller().setData(transaction);
            transactionsBox.getChildren().add(item.root());
            
            double signed = transaction.type() == TransactionType.INCOME ? transaction.amount() : -transaction.amount();
            String valCode = transaction.valcode();
            currencyAmounts.merge(valCode, signed, Double::sum);
        }
        boolean isSingleCurrency = currencyAmounts.size() == 1;
        String currency = isSingleCurrency ? currencyAmounts.keySet().iterator().next() : "UAH";
        total = CurrencyHandler.getInstance().ConvertToUAH(currencyAmounts, date)
            .stream().mapToDouble(Double::doubleValue).sum();
            
        amountText.setText(String.format("Total: %+.2f %s", total, currency));
        
        cellRoot.setOnMouseClicked(event -> {
            if (onClick != null) onClick.run();
        });
    }

    public double getAmount() {
        return total;
    } 

    public void setBackgroundColor(String hexColor) {
        cellRoot.setStyle(BASE_STYLE + String.format(" -fx-background-color: %s", hexColor));
    }
}