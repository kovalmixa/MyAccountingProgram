package MyAccountingProgram.viewControllers.cell.transaction;

import MyAccountingProgram.database.TransactionController;
import MyAccountingProgram.database.TransactionController.Transaction;
import MyAccountingProgram.database.TransactionController.TransactionType;
import MyAccountingProgram.database.TransactionTypeController;
import MyAccountingProgram.database.TransactionTypeController.Category;
import MyAccountingProgram.handlers.AppContext;
import MyAccountingProgram.handlers.ResourcesHandler;
import MyAccountingProgram.viewControllers.prefabs.CategoryStringConverter;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.math.BigDecimal;
import java.time.LocalDate;

public class TransactionEditController {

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
    private Transaction editing;

    @FXML
    public void initialize() {
        typeOption.setConverter(new CategoryStringConverter());
        typeOption.setPromptText("Type");
        typeOption.getItems().setAll(typeController.getAllCategories());
        if (!typeOption.getItems().isEmpty()) typeOption.getSelectionModel().selectFirst();

        currencyType.getItems().setAll(TransactionController.SUPPORTED_CURRENCIES);
        currencyType.getSelectionModel().selectFirst();

        commitButton.setOnAction(event -> save());
    }

    /**
     * Передаёт в окно день и (опционально) транзакцию для редактирования.
     * При transaction == null окно работает как "добавить".
     */
    public void setData(LocalDate date, Transaction transaction) {
        this.date = date;
        this.editing = transaction;
        if (transaction == null) return;

        this.date = transaction.date();
        selectCategoryOf(transaction);

        if (!currencyType.getItems().contains(transaction.valcode())) {
            currencyType.getItems().add(transaction.valcode());
        }
        currencyType.setValue(transaction.valcode());

        quantityTextField.setText(BigDecimal.valueOf(transaction.amount()).stripTrailingZeros().toPlainString());
    }

    /** Тип транзакции хранится как название в description, поэтому ищем категорию по названию и потоку. */
    private void selectCategoryOf(Transaction transaction) {
        boolean income = transaction.type() == TransactionType.INCOME;
        String name = transaction.description() == null || transaction.description().isBlank()
                ? (income ? "Income" : "Loss") : transaction.description();

        for (Category category : typeOption.getItems()) {
            if (category.name().equals(name) && category.flowType() == transaction.type()) {
                typeOption.setValue(category);
                return;
            }
        }
        // Тип мог быть удалён после создания транзакции - добавляем его в список, чтобы не потерять при сохранении
        Category missing = new Category(-1, name, transaction.type(), true);
        typeOption.getItems().add(0, missing);
        typeOption.setValue(missing);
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

        if (editing == null) {
            transactionController.addTransaction(date, category.flowType(), currency, amount, category.name());
        } else {
            transactionController.updateTransaction(editing.id(), date, category.flowType(), currency, amount, category.name());
        }
        ((Stage) commitButton.getScene().getWindow()).close();
    }

    private Window owner() {
        return commitButton.getScene() == null ? null : commitButton.getScene().getWindow();
    }
}
