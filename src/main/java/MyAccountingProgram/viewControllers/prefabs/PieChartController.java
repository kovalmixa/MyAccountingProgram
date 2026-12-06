package MyAccountingProgram.viewControllers.prefabs;

import javafx.fxml.FXML;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.chart.PieChart;
import javafx.scene.control.Label;
import javafx.scene.input.MouseEvent;
import javafx.scene.paint.Color;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public class PieChartController {

    public record InnerPieChartController(
            String name,
            Double amount,
            Color color
    ) {}

    @FXML
    private PieChart pieChart;

    private final Map<String, PieChart.Data> slicesByName = new HashMap<>();
    private final Map<String, Color> colorsByName = new HashMap<>();
    private Consumer<PieChart.Data> onSliceClickedListener;

    @FXML
    public void initialize() {
        configure();
    }

    public void bind(PieChart chart) {
        this.pieChart = chart;
        configure();
    }

    private void configure() {
        pieChart.setClockwise(true);
        pieChart.setLabelLineLength(10);
        pieChart.setLegendVisible(true);
        pieChart.setStartAngle(90);
    }

    /**
     * Приводит диаграмму к списку items. Существующие срезы (по имени) только меняют значение,
     * исчезнувшие удаляются, новые добавляются. Срезы с нулевым значением не показываются.
     */
    public void setData(List<InnerPieChartController> items, String title) {
        pieChart.setTitle(title);

        Map<String, InnerPieChartController> wanted = new LinkedHashMap<>();
        if (items != null) {
            for (InnerPieChartController item : items) {
                if (item.amount() != null && Math.abs(item.amount()) > 0) wanted.put(item.name(), item);
            }
        }

        slicesByName.entrySet().removeIf(entry -> {
            if (wanted.containsKey(entry.getKey())) return false;
            pieChart.getData().remove(entry.getValue());
            colorsByName.remove(entry.getKey());
            return true;
        });

        for (InnerPieChartController item : wanted.values()) {
            double value = Math.abs(item.amount());
            PieChart.Data slice = slicesByName.get(item.name());
            if (slice == null) {
                slice = new PieChart.Data(item.name(), value);
                slicesByName.put(item.name(), slice);
                colorsByName.put(item.name(), item.color());
                pieChart.getData().add(slice);
                watchNode(slice);
            } else {
                slice.setPieValue(value);
                colorsByName.put(item.name(), item.color());
                applySliceColor(slice);
            }
        }

        syncLegendColors();
        Platform.runLater(this::syncLegendColors);
    }

    private void watchNode(PieChart.Data slice) {
        slice.nodeProperty().addListener((obs, oldNode, newNode) -> {
            if (newNode != null) initNode(slice, newNode);
        });
        if (slice.getNode() != null) initNode(slice, slice.getNode());
    }

    private void initNode(PieChart.Data slice, Node node) {
        node.addEventHandler(MouseEvent.MOUSE_CLICKED, event -> {
            if (onSliceClickedListener != null) onSliceClickedListener.accept(slice);
        });
        applySliceColor(slice);
    }

    private void applySliceColor(PieChart.Data slice) {
        Color color = colorsByName.get(slice.getName());
        if (slice.getNode() != null && color != null) {
            slice.getNode().setStyle("-fx-pie-color: " + toHex(color) + ";");
        }
    }

    private void syncLegendColors() {
        for (Node node : pieChart.lookupAll(".chart-legend-item")) {
            if (node instanceof Label label && label.getGraphic() != null) {
                Color color = colorsByName.get(label.getText());
                if (color != null) label.getGraphic().setStyle("-fx-background-color: " + toHex(color) + ";");
            }
        }
    }

    private String toHex(Color color) {
        return String.format("#%02X%02X%02X",
                (int) (color.getRed() * 255),
                (int) (color.getGreen() * 255),
                (int) (color.getBlue() * 255));
    }

    public void setOnSliceClicked(Consumer<PieChart.Data> listener) {
        this.onSliceClickedListener = listener;
    }

    public PieChart getPieChart() {
        return pieChart;
    }
}