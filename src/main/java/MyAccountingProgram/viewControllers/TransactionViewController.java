package MyAccountingProgram.viewControllers;

import MyAccountingProgram.database.TransactionController.Transaction;
import MyAccountingProgram.database.TransactionController.TransactionType;
import javafx.fxml.FXML;
import javafx.scene.paint.Color;
import javafx.scene.text.Text;

import java.util.Locale;

public class TransactionViewController {

    @FXML
    private Text typeText;

    @FXML
    private Text quantityText;

    public void setData(Transaction transaction) {
        boolean income = transaction.type() == TransactionType.INCOME;
        String category = transaction.description();
        if (category == null || category.isBlank()) category = income ? "Income" : "Loss";

        typeText.setText(category);
        quantityText.setText(String.format(Locale.ROOT, "%s%.2f %s",
                income ? "+" : "-", transaction.amount(), transaction.valcode()));
        // quantityText.setFill(income ? Color.web("#2e7d32") : Color.web("#c62828"));
    }
}
