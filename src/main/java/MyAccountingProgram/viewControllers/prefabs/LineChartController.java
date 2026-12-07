package MyAccountingProgram.viewControllers.prefabs;

import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.chart.AreaChart;
import javafx.scene.chart.XYChart;
import javafx.scene.paint.Color;
import javafx.scene.text.Text;

import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.TreeMap;

import MyAccountingProgram.handlers.FFHelper;

public class LineChartController {
    private double sumValue;
    private double slopeValue;

    @FXML
    private AreaChart<Number, Number> lineChart;

    @FXML
    private Text sumText;

    @FXML
    private Text linePercText;

    public void setData(String title, Map<YearMonth, Double> points) {
        setData(title, points, Color.web("#36b5f4"));
    }

    public void setData(String title, Map<YearMonth, Double> points, Color lineColor) {
        lineChart.getData().clear();
        if (points == null || points.isEmpty()) return;

        sumValue = points.values().stream().mapToDouble(Double::doubleValue).sum();
        YearMonth startDate = points.keySet().iterator().next();
        Map<Double, Double> pointsDouble = new TreeMap<>();

        for (var entry : points.entrySet()) {
            double monthsFromStart = (double) ChronoUnit.MONTHS.between(startDate, entry.getKey());
            pointsDouble.put(monthsFromStart, entry.getValue());
        }

        lineChart.setTitle(title);
        lineChart.setLegendVisible(true);
        lineChart.setCreateSymbols(false);

        XYChart.Series<Number, Number> series = new XYChart.Series<>();
        series.setName(title);
        points.forEach((date, rate) -> {
            double x = (double) ChronoUnit.MONTHS.between(startDate, date);
            series.getData().add(new XYChart.Data<>(x, rate));
        });
        lineChart.getData().add(series);

        String colorHex = FFHelper.colorToHex(lineColor);
        String rgbaFill = String.format("rgba(%d, %d, %d, 0.15)",
                (int) (lineColor.getRed() * 255),
                (int) (lineColor.getGreen() * 255),
                (int) (lineColor.getBlue() * 255));

        javafx.application.Platform.runLater(() -> {
            if (series.getNode() != null) {
                Node lineNode = series.getNode().lookup(".chart-series-area-line");
                if (lineNode != null) lineNode.setStyle("-fx-stroke: " + colorHex + "; -fx-stroke-width: 2px;");
                Node fillNode = series.getNode().lookup(".chart-series-area-fill");
                if (fillNode != null) fillNode.setStyle("-fx-fill: " + rgbaFill + ";");
            }
        });

        slopeValue = 0.0;
        double percentGrowth = 0.0;

        if (points.size() >= 2) {
            var linRegParams = FFHelper.getLineRegressionParams(pointsDouble);
            slopeValue = linRegParams.a();

            XYChart.Series<Number, Number> trendSeries = new XYChart.Series<>();
            trendSeries.setName("Тренд");

            YearMonth endDate = points.keySet().stream().max(YearMonth::compareTo).orElse(startDate);
            double startX = 0;
            double endX = (double) ChronoUnit.MONTHS.between(startDate, endDate);
            double startY = linRegParams.a() * startX + linRegParams.b();
            double endY = linRegParams.a() * endX + linRegParams.b();

            percentGrowth = (startY != 0) ? ((endY - startY) / Math.abs(startY)) * 100.0 : 0.0;
            trendSeries.getData().add(new XYChart.Data<>(startX, startY));
            trendSeries.getData().add(new XYChart.Data<>(endX, endY));

            lineChart.getData().add(trendSeries);
            javafx.application.Platform.runLater(() -> {
                if (trendSeries.getNode() != null) {
                    Node trendLineNode = trendSeries.getNode().lookup(".chart-series-area-line");
                    if (trendLineNode != null) {
                        trendLineNode.setStyle(
                                "-fx-stroke: " + colorHex + "; " +
                                "-fx-stroke-dash-array: 5 5; " +
                                "-fx-stroke-width: 2px;"
                        );
                    }
                    Node trendFillNode = trendSeries.getNode().lookup(".chart-series-area-fill");
                    if (trendFillNode != null) trendFillNode.setStyle("-fx-fill: transparent;");
                }
            });
        }

        setSumValueText(String.format("Total: %.2f", sumValue));
        setSumTextColor(FFHelper.signColor(sumValue));

        setSlopeText(String.format("Growth: %.2f%%", percentGrowth));
        setSlopeTextColor(FFHelper.signColor(percentGrowth));
    }

    public void setSumValueText(String text) { sumText.setText(text); }
    public void setSumTextColor(Color color) { sumText.setFill(color); }
    public double getSumValue() { return sumValue; } 
    public void setSlopeText(String text) { linePercText.setText(text); }
    public void setSlopeTextColor(Color color) { linePercText.setFill(color); }
    public double slopeValue() { return slopeValue; }
}