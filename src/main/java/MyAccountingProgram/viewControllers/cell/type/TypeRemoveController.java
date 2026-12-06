package MyAccountingProgram.viewControllers.cell.type;

import MyAccountingProgram.database.TransactionTypeController;
import MyAccountingProgram.database.TransactionTypeController.Category;
import MyAccountingProgram.handlers.AppContext;
import MyAccountingProgram.handlers.ResourcesHandler;
import MyAccountingProgram.viewControllers.prefabs.CategoryStringConverter;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;

public class TypeRemoveController {

    private final ResourcesHandler resources = ResourcesHandler.getInstance();
    private final TransactionTypeController typeController = AppContext.getInstance().types();

    @FXML
    private ComboBox<Category> typeOption;

    @FXML
    private Button commitButton;

    @FXML
    public void initialize() {
        typeOption.setConverter(new CategoryStringConverter());
        typeOption.setPromptText("Type");
        reloadTypes();
        commitButton.setOnAction(event -> deleteSelected());
    }

    private void reloadTypes() {
        typeOption.getItems().setAll(typeController.getAllCategories());
        if (typeOption.getItems().isEmpty()) typeOption.setValue(null);
        else typeOption.getSelectionModel().selectFirst();
    }

    private void deleteSelected() {
        Category selected = typeOption.getValue();
        if (selected == null) {
            resources.showWarning(commitButton.getScene().getWindow(), "There are no types to delete.");
            return;
        }
        typeController.deleteCategory(selected.id());
        reloadTypes();
    }
}
