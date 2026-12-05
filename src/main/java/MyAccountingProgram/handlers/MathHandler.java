package MyAccountingProgram.handlers;

import javafx.scene.paint.Color;

public class MathHandler {
    public static String colorToHex(Color color){
        String hexColor = String.format("#%02X%02X%02X",
            (int) (color.getRed() * 255),
            (int) (color.getGreen() * 255),
            (int) (color.getBlue() * 255));
        return hexColor;
    }
}
