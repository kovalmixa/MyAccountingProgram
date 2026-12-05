package MyAccountingProgram.handlers;

import java.io.IOException;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.layout.AnchorPane;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

public class ResourcesHandler {
    private static ResourcesHandler instance;

    public record Loaded<T>(Parent root, T controller) {}

    private ResourcesHandler() {}

    public static ResourcesHandler getInstance() {
        if (instance == null) instance = new ResourcesHandler();
        return instance;
    }

    public Parent loadFXML(String fxmlFile) {
        Loaded<Object> loaded = loadWithController(fxmlFile);
        return loaded == null ? null : loaded.root();
    }

    public <T> Loaded<T> loadWithController(String fxmlFile) {
        try {
            String path = fxmlFile.startsWith("/") ? fxmlFile : "/" + fxmlFile;
            var resource = getClass().getResource(path);
            if (resource == null) throw new IllegalArgumentException("Error: File not found at path: " + path);
            FXMLLoader loader = new FXMLLoader(resource);
            Parent root = loader.load();
            return new Loaded<>(root, loader.<T>getController());
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }

    public void setupRootToAnchorPane(AnchorPane contentArea, Parent root) {
        contentArea.getChildren().setAll(root);
        AnchorPane.setTopAnchor(root, 0.0);
        AnchorPane.setBottomAnchor(root, 0.0);
        AnchorPane.setLeftAnchor(root, 0.0);
        AnchorPane.setRightAnchor(root, 0.0);
    }

    /** Показывает корень в модальном окне и ждёт его закрытия. */
    public void showModal(String title, Parent root, Window owner) {
        Stage stage = new Stage();
        stage.initModality(Modality.APPLICATION_MODAL);
        if (owner != null) stage.initOwner(owner);
        stage.setTitle(title);
        stage.setScene(new Scene(root));
        stage.setResizable(false);
        stage.showAndWait();
    }

    public void showWarning(Window owner, String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING, message, ButtonType.OK);
        if (owner != null) alert.initOwner(owner);
        alert.setHeaderText(null);
        alert.showAndWait();
    }
}
