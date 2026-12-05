package MyAccountingProgram.viewControllers;

import MyAccountingProgram.database.TransactionController;
import MyAccountingProgram.database.TransactionTypeController;
import MyAccountingProgram.database.TransactionTypeController.Category;
import MyAccountingProgram.handlers.AppContext;
import MyAccountingProgram.handlers.ResourcesHandler;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.time.LocalDate;

public class EditTransactionController {

    private final ResourcesHandler resources = ResourcesHandler.getInstance();
    private final TransactionController transactionController = AppContext.getInstance().transactions();
    private final TransactionTypeController typeController = AppContext.getInstance().types();

    @FXML
    private ComboBox<Category> typeOption;

    @FXML
    private ComboBox<String> currencyType;

    @FXML
    private TextField quantityTextField;

    @FXML
    private Button commitButton;

    private LocalDate date = LocalDate.now();

    @FXML
    public void initialize() {
        typeOption.setConverter(new CategoryStringConverter());
        typeOption.setPromptText("Type");
        typeOption.getItems().setAll(typeController.getAllCategories());
        if (!typeOption.getItems().isEmpty()) typeOption.getSelectionModel().selectFirst();

        currencyType.getItems().setAll("UAH", "USD");
        currencyType.getSelectionModel().selectFirst();

        commitButton.setOnAction(event -> save());
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    private void save() {
        Category category = typeOption.getValue();
        if (category == null) {
            resources.showWarning(owner(), "There are no transaction types yet. Add a type first.");
            return;
        }
        String currency = currencyType.getValue();
        if (currency == null) {
            resources.showWarning(owner(), "Choose a currency.");
            return;
        }

        double amount;
        try {
            amount = Double.parseDouble(quantityTextField.getText().trim().replace(',', '.'));
        } catch (NumberFormatException | NullPointerException e) {
            resources.showWarning(owner(), "Enter the quantity as a number.");
            return;
        }
        if (!(amount > 0) || Double.isInfinite(amount)) {
            resources.showWarning(owner(), "The quantity must be greater than zero.");
            return;
        }

        transactionController.addTransaction(date, category.flowType(), currency, amount, category.name());
        ((Stage) commitButton.getScene().getWindow()).close();
    }

    private Window owner() {
        return commitButton.getScene() == null ? null : commitButton.getScene().getWindow();
    }
}
