package MyAccountingProgram.handlers;

import java.util.Locale;
import java.util.Map;

import javafx.scene.paint.Color;

public class FFHelper {

    private static final Color POSITIVE_COLOR = Color.web("#2e7d32");
    private static final Color NEGATIVE_COLOR = Color.web("#c62828");

    public record LineRegressionParams(double a, double b) {}

    public static String colorToHex(Color color){
        String hexColor = String.format("#%02X%02X%02X",
            (int) (color.getRed() * 255),
            (int) (color.getGreen() * 255),
            (int) (color.getBlue() * 255));
        return hexColor;
    }

    public static Color signColor(Double value) {
        if (value == null) return Color.GRAY;
        return value < 0 ? NEGATIVE_COLOR : POSITIVE_COLOR;
    }

    public static String formatMoney(double amount, String currency) {
        return String.format(Locale.ROOT, "%+.2f %s", amount, currency);
    }

    public static Double relativeChange(Double current, Double previous) {
        if (current == null || previous == null) return null;
        if (previous == 0) return current == 0 ? 0.0 : null;
        return (current - previous) / Math.abs(previous) * 100.0;
    }

    public static String gradientColorHex(double min, double max, double value) {
        if (value == 0) return FFHelper.colorToHex(Color.WHITE);

        double extreme = value > 0 ? max : -min;
        double intensity = extreme == 0 ? 0 : Math.min(1.0, Math.abs(value) / extreme);
        Color base = value > 0 ? Color.GREEN : Color.RED;
        return FFHelper.colorToHex(Color.WHITE.interpolate(base, 0.15 + 0.6 * intensity));
    }

    public static LineRegressionParams getLineRegressionParams(Map<Double, Double> points) {
        if (points.size() < 2) throw new IllegalArgumentException("For linear regression, a minimum of 2 points is required.");
        double meanX = points.keySet().stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
        double meanY = points.values().stream().mapToDouble(Double::doubleValue).average().orElse(0.0);
        double numerator = 0.0, denominator = 0.0;
        
        for (var entry : points.entrySet()) {
            double dx = entry.getKey() - meanX;
            double dy = entry.getValue() - meanY;
            numerator += dx * dy;
            denominator += dx * dx;
        }

        double a = numerator / denominator;
        double b = meanY - a * meanX;
        return new LineRegressionParams(a, b);
    }

}
