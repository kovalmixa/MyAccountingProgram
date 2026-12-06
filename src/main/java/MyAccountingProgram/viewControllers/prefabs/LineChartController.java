package MyAccountingProgram.viewControllers.prefabs;

import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.chart.AreaChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.ComboBox;
import javafx.scene.paint.Color;
import javafx.scene.text.Text;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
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

    @FXML
    private ComboBox<String> rateCurrencyComboBox;

    public void setupCurrencySelector(List<String> currencies, String selectedCurrency, Runnable onCurrencyChanged) {
        if (rateCurrencyComboBox != null) {
            rateCurrencyComboBox.setVisible(true);
            rateCurrencyComboBox.setManaged(true);
            rateCurrencyComboBox.getItems().setAll(currencies);
            rateCurrencyComboBox.setValue(selectedCurrency);

            rateCurrencyComboBox.valueProperty().addListener((obs, oldVal, newVal) -> {
                if (newVal != null && !newVal.equals(oldVal)) {
                    onCurrencyChanged.run();
                }
            });
        }
    }

    public String getSelectedRateCurrency() {
        return rateCurrencyComboBox != null ? rateCurrencyComboBox.getValue() : null;
    }

    public void setData(String title, Map<LocalDate, Double> points) {
        setData(title, points, Color.web("#f44336"));
    }

    public void setData(String title, Map<LocalDate, Double> points, Color lineColor) {
    lineChart.getData().clear();
    if (points == null || points.isEmpty()) return;

    sumValue = points.values().stream().mapToDouble(Double::doubleValue).sum();
    LocalDate startDate = points.keySet().iterator().next();
    Map<Double, Double> pointsDouble = new TreeMap<>();

    for (var entry : points.entrySet()) {
        double daysFromStart = (double) ChronoUnit.DAYS.between(startDate, entry.getKey());
        pointsDouble.put(daysFromStart, entry.getValue());
    }

    lineChart.setTitle(title);
    lineChart.setLegendVisible(true);
    lineChart.setCreateSymbols(false);

    // 1. Основная серия данных с заливкой
    XYChart.Series<Number, Number> series = new XYChart.Series<>();
    series.setName(title);
    points.forEach((date, rate) -> {
        double x = (double) ChronoUnit.DAYS.between(startDate, date);
        series.getData().add(new XYChart.Data<>(x, rate));
    });
    lineChart.getData().add(series);

    String colorHex = FFHelper.colorToHex(lineColor);
    String rgbaFill = String.format("rgba(%d, %d, %d, 0.15)",
            (int) (lineColor.getRed() * 255),
            (int) (lineColor.getGreen() * 255),
            (int) (lineColor.getBlue() * 255));

    // Стилизуем основную серию (линия + заливка)
    javafx.application.Platform.runLater(() -> {
        if (series.getNode() != null) {
            Node lineNode = series.getNode().lookup(".chart-series-area-line");
            if (lineNode != null) {
                lineNode.setStyle("-fx-stroke: " + colorHex + "; -fx-stroke-width: 2px;");
            }
            Node fillNode = series.getNode().lookup(".chart-series-area-fill");
            if (fillNode != null) {
                // Важно: для Path используется -fx-fill, а не -fx-background-color
                fillNode.setStyle("-fx-fill: " + rgbaFill + ";");
            }
        }
    });

    // 2. Линия тренда (только пунктир без заливки)
    slopeValue = 0.0;
    if (points.size() >= 2) {
        var linRegParams = FFHelper.getLineRegressionParams(pointsDouble);
        slopeValue = linRegParams.a();

        XYChart.Series<Number, Number> trendSeries = new XYChart.Series<>();
        trendSeries.setName("Тренд");

        LocalDate endDate = points.keySet().stream().max(LocalDate::compareTo).orElse(startDate);

        double startX = 0;
        double endX = (double) ChronoUnit.DAYS.between(startDate, endDate);

        double startY = linRegParams.a() * startX + linRegParams.b();
        double endY = linRegParams.a() * endX + linRegParams.b();

        trendSeries.getData().add(new XYChart.Data<>(startX, startY));
        trendSeries.getData().add(new XYChart.Data<>(endX, endY));

        lineChart.getData().add(trendSeries);

        // Настраиваем линию тренда
        javafx.application.Platform.runLater(() -> {
            if (trendSeries.getNode() != null) {
                // Стилизуем саму линию тренда
                Node trendLineNode = trendSeries.getNode().lookup(".chart-series-area-line");
                if (trendLineNode != null) {
                    trendLineNode.setStyle(
                            "-fx-stroke: " + colorHex + "; " +
                            "-fx-stroke-dash-array: 5 5; " +
                            "-fx-stroke-width: 2px;"
                    );
                }

                // Полностью убираем заливку у тренда через -fx-fill
                Node trendFillNode = trendSeries.getNode().lookup(".chart-series-area-fill");
                if (trendFillNode != null) {
                    trendFillNode.setStyle("-fx-fill: transparent;");
                }
            }
        });
    }

    setSumValueText(String.format("Total: %.2f", sumValue));
    setSumTextColor(FFHelper.signColor(sumValue));

    setSlopeText(String.format("Growth: %.2f", slopeValue) + '%');
    setSlopeTextColor(FFHelper.signColor(slopeValue));
}


    public void setSumValueText(String text) { sumText.setText(text); }
    public void setSumTextColor(Color color) { sumText.setFill(color); }
    public double getSumValue() { return sumValue; } 
    public void setSlopeText(String text) { linePercText.setText(text); }
    public void setSlopeTextColor(Color color) { linePercText.setFill(color); }
    public double slopeValue() { return slopeValue; }
}