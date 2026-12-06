package MyAccountingProgram.viewControllers.cell.transaction;

import MyAccountingProgram.database.TransactionController.Transaction;
import MyAccountingProgram.database.TransactionController.TransactionType;
import javafx.fxml.FXML;
import javafx.scene.Cursor;
import javafx.scene.layout.HBox;
import javafx.scene.text.Text;

import java.util.Locale;

public class TransactionViewController {
    private static final String BASE_STYLE = "-fx-border-color: #c8c8c8; -fx-padding: 4;";

    @FXML
    private HBox rootHbox;

    @FXML
    private Text typeText;

    @FXML
    private Text quantityText;

    private Runnable selectionAction;

    @FXML
    public void initialize() {
        rootHbox.setCursor(Cursor.HAND);
        rootHbox.setOnMouseClicked(event -> {
            if (selectionAction != null) {
                selectionAction.run();
            }
        });
    }

    public void setData(Transaction transaction) {
        boolean income = transaction.type() == TransactionType.INCOME;
        String category = transaction.description();
        if (category == null || category.isBlank()) category = income ? "Income" : "Loss";

        typeText.setText(category);
        quantityText.setText(String.format(Locale.ROOT, "%s%.2f %s",
                income ? "+" : "-", transaction.amount(), transaction.valcode()));
    }

    public void setBackgroundColor(String hexColor) {
        rootHbox.setStyle(BASE_STYLE + String.format(" -fx-background-color: %s", hexColor));
    }

    public void setSelectionAction(Runnable action) {
        this.selectionAction = action;
    }
}