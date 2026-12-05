package MyAccountingProgram.database;

import MyAccountingProgram.database.TransactionController.TransactionType;
import MyAccountingProgram.handlers.DataBaseHandler;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class TransactionTypeController {
    public record Category(
            int id,
            String name,
            TransactionType flowType,
            boolean inReport
    ) {}

    public TransactionTypeController() {
        String sql = """
                CREATE TABLE IF NOT EXISTS transaction_categories (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    name TEXT NOT NULL UNIQUE,
                    flow_type TEXT NOT NULL,
                    in_report INTEGER NOT NULL DEFAULT 1
                );
                """;
        try (Connection conn = DriverManager.getConnection(DataBaseHandler.DB_URL);
             Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
            migrateInReportColumn(conn);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private void migrateInReportColumn(Connection conn) throws SQLException {
        boolean hasColumn = false;
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("PRAGMA table_info(transaction_categories)")) {
            while (rs.next()) {
                if ("in_report".equalsIgnoreCase(rs.getString("name"))) hasColumn = true;
            }
        }
        if (!hasColumn) {
            try (Statement stmt = conn.createStatement()) {
                stmt.execute("ALTER TABLE transaction_categories ADD COLUMN in_report INTEGER NOT NULL DEFAULT 1");
            }
        }
    }

    public boolean addCategory(String name, TransactionType flowType) {
        return addCategory(name, flowType, true);
    }

    public boolean addCategory(String name, TransactionType flowType, boolean inReport) {
        String sql = "INSERT OR IGNORE INTO transaction_categories (name, flow_type, in_report) VALUES (?, ?, ?)";

        try (Connection conn = DriverManager.getConnection(DataBaseHandler.DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, name.trim());
            pstmt.setString(2, flowType.name());
            pstmt.setInt(3, inReport ? 1 : 0);
            return pstmt.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public List<Category> getAllCategories() {
        List<Category> list = new ArrayList<>();
        String sql = "SELECT id, name, flow_type, in_report FROM transaction_categories ORDER BY flow_type, name ASC";

        try (Connection conn = DriverManager.getConnection(DataBaseHandler.DB_URL);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) list.add(mapRow(rs));
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public List<Category> getCategoriesByType(TransactionType flowType) {
        List<Category> list = new ArrayList<>();
        String sql = "SELECT id, name, flow_type, in_report FROM transaction_categories WHERE flow_type = ? ORDER BY name ASC";

        try (Connection conn = DriverManager.getConnection(DataBaseHandler.DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, flowType.name());

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public void deleteCategory(int id) {
        String sql = "DELETE FROM transaction_categories WHERE id = ?";
        try (Connection conn = DriverManager.getConnection(DataBaseHandler.DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private Category mapRow(ResultSet rs) throws SQLException {
        return new Category(
                rs.getInt("id"),
                rs.getString("name"),
                TransactionType.valueOf(rs.getString("flow_type")),
                rs.getInt("in_report") != 0
        );
    }
}
