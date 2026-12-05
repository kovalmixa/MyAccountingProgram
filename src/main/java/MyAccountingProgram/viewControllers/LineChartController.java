package MyAccountingProgram.viewControllers;

import javafx.fxml.FXML;
import javafx.scene.chart.LineChart;
import javafx.scene.chart.XYChart;
import javafx.scene.text.Text;

import java.time.LocalDate;
import java.util.Map;

public class LineChartController {

    @FXML
    private LineChart<String, Number> lineChart;

    @FXML
    private Text value;

    @FXML
    private Text linePerc;

    public void setData(String title, Map<LocalDate, Double> points, String valueText, String percentText) {
        lineChart.setTitle(title);
        lineChart.setLegendVisible(false);
        lineChart.setCreateSymbols(false);

        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName(title);
        points.forEach((date, rate) -> series.getData().add(new XYChart.Data<>(date.toString(), rate)));
        lineChart.getData().clear();
        lineChart.getData().add(series);

        value.setText(valueText);
        linePerc.setText(percentText);
    }
}
