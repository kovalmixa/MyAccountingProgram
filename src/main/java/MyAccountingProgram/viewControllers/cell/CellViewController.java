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
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class CellViewController {
    private static final DateTimeFormatter DAY_FORMAT = DateTimeFormatter.ofPattern("dd.MM EEE", Locale.ENGLISH);
    private static final String BASE_STYLE = "-fx-padding: 4;";

    private final List<Loaded<TransactionViewController>> itemPool = new ArrayList<>();
    private final Map<String, Double> currencyAmounts = new HashMap<>();
    private double total = 0.0;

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
        total = 0.0;

        int needed = transactions.size();
        for (int i = 0; i < needed; i++) {
            Loaded<TransactionViewController> item = getOrCreateItem(i);
            Transaction transaction = transactions.get(i);

            if (item != null) {
                item.root().setVisible(true);
                item.root().setManaged(true);
                item.controller().setData(transaction);
            }

            double signed = transaction.type() == TransactionType.INCOME ? transaction.amount() : -transaction.amount();
            currencyAmounts.merge(transaction.valcode(), signed, Double::sum);
        }

        for (int i = needed; i < itemPool.size(); i++) {
            Loaded<TransactionViewController> item = itemPool.get(i);
            if (item != null) {
                item.root().setVisible(false);
                item.root().setManaged(false);
            }
        }

        if (!currencyAmounts.isEmpty()) {
            boolean isSingleCurrency = currencyAmounts.size() == 1;
            String currency = isSingleCurrency ? currencyAmounts.keySet().iterator().next() : "UAH";
            total = CurrencyHandler.getInstance().ConvertToUAH(currencyAmounts, date)
                    .stream().mapToDouble(Double::doubleValue).sum();
            amountText.setText(String.format(Locale.ROOT, "Total: %+.2f %s", total, currency));
        } else {
            amountText.setText(String.format(Locale.ROOT, "Total: %+.2f %s", 0.0, "UAH"));
        }

        cellRoot.setOnMouseClicked(event -> {
            if (onClick != null) onClick.run();
        });
    }

    private Loaded<TransactionViewController> getOrCreateItem(int index) {
        if (index < itemPool.size()) return itemPool.get(index);
        Loaded<TransactionViewController> loaded =
                ResourcesHandler.getInstance().loadWithController("/cell/transaction/TransactionView.fxml");
        if (loaded != null) {
            itemPool.add(loaded);
            transactionsBox.getChildren().add(loaded.root());
        }
        return loaded;
    }

    public void clear() {
        dayText.setText("");
        amountText.setText("");
        currencyAmounts.clear();
        total = 0.0;
        for (Loaded<TransactionViewController> item : itemPool) {
            if (item != null) {
                item.root().setVisible(false);
                item.root().setManaged(false);
            }
        }
        cellRoot.setStyle(BASE_STYLE);
        cellRoot.setOnMouseClicked(null);
    }

    public double getAmount() {
        return total;
    }

    public void setBackgroundColor(String hexColor) {
        cellRoot.setStyle(BASE_STYLE + String.format(" -fx-background-color: %s;", hexColor));
    }
}