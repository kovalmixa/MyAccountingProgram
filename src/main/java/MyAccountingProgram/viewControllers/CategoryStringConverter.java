package MyAccountingProgram.viewControllers;

import MyAccountingProgram.database.TransactionController.TransactionType;
import MyAccountingProgram.database.TransactionTypeController.Category;
import javafx.util.StringConverter;

public class CategoryStringConverter extends StringConverter<Category> {
    @Override
    public String toString(Category category) {
        if (category == null) return "";
        return category.name() + (category.flowType() == TransactionType.INCOME ? " (Income)" : " (Loss)");
    }

    @Override
    public Category fromString(String string) {
        return null; // ComboBox не редактируемый
    }
}
