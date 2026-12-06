package MyAccountingProgram.viewControllers.cell.type;

import MyAccountingProgram.database.TransactionController.TransactionType;
import MyAccountingProgram.database.TransactionTypeController;
import MyAccountingProgram.handlers.AppContext;
import MyAccountingProgram.handlers.ResourcesHandler;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import javafx.stage.Window;

public class TypeEditController {
    private static final String IN_REPORT_YES = "In the report: Yes";
    private static final String IN_REPORT_NO = "In the report: No";
    private static final String FLOW_INCOME = "Income";
    private static final String FLOW_LOSS = "Loss";

    private final ResourcesHandler resources = ResourcesHandler.getInstance();
    private final TransactionTypeController typeController = AppContext.getInstance().types();

    @FXML
    private TextField typeTextField;

    @FXML
    private ComboBox<String> usageInReportOption;

    @FXML
    private ComboBox<String> flowTypeOption;

    @FXML
    private Button commitButton;

    @FXML
    public void initialize() {
        usageInReportOption.getItems().setAll(IN_REPORT_YES, IN_REPORT_NO);
        usageInReportOption.getSelectionModel().selectFirst();

        flowTypeOption.getItems().setAll(FLOW_INCOME, FLOW_LOSS);
        flowTypeOption.getSelectionModel().selectFirst();

        commitButton.setOnAction(event -> save());
    }

    private void save() {
        String name = typeTextField.getText() == null ? "" : typeTextField.getText().trim();
        if (name.isEmpty()) {
            resources.showWarning(owner(), "Enter the type name.");
            return;
        }

        TransactionType flowType = FLOW_INCOME.equals(flowTypeOption.getValue())
                ? TransactionType.INCOME : TransactionType.EXPENSE;
        boolean inReport = IN_REPORT_YES.equals(usageInReportOption.getValue());

        if (!typeController.addCategory(name, flowType, inReport)) {
            resources.showWarning(owner(), "A type with this name already exists.");
            return;
        }
        ((Stage) commitButton.getScene().getWindow()).close();
    }

    private Window owner() {
        return commitButton.getScene() == null ? null : commitButton.getScene().getWindow();
    }
}
