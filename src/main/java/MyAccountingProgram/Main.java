package MyAccountingProgram;

import MyAccountingProgram.handlers.ResourcesHandler;
import javafx.application.Application;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class Main extends Application{
    public static void main(String[] args){
        Main.launch(args);
    }
    
    @Override
    public void start(Stage stage) {
        try {
            ResourcesHandler resourcesHandler = ResourcesHandler.getInstance();
            Parent root = resourcesHandler.loadFXML("/MainLayout.fxml");
            Scene scene = new Scene(root);
            stage.setOnCloseRequest(event -> { System.exit(0); });
            stage.setScene(scene);
            stage.setTitle("My Accounting Program");
            stage.setMaximized(true);
            stage.show();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
