package MyAccountingProgram.database;

import MyAccountingProgram.handlers.DataBaseHandler;

import java.sql.*;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

public class TransactionController {

    public static final List<String> SUPPORTED_CURRENCIES = List.of("UAH", "USD");

    public enum TransactionType {
        INCOME,
        EXPENSE
    }

    public record Transaction(
            int id,
            LocalDate date,
            TransactionType type,
            String valcode,
            double amount,
            String description
    ) {}

    public TransactionController() {
        initTable();
    }

    private void initTable() {
        String sql = """
                CREATE TABLE IF NOT EXISTS transactions (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    date TEXT NOT NULL,
                    type TEXT NOT NULL,
                    valcode TEXT NOT NULL,
                    amount REAL NOT NULL,
                    description TEXT
                );
                """;
        try (Connection conn = DriverManager.getConnection(DataBaseHandler.DB_URL);
             Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public void addTransaction(LocalDate date, TransactionType type, String valcode, double amount, String description) {
        String sql = "INSERT INTO transactions (date, type, valcode, amount, description) VALUES (?, ?, ?, ?, ?)";

        try (Connection conn = DriverManager.getConnection(DataBaseHandler.DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, date.toString());
            pstmt.setString(2, type.name());
            pstmt.setString(3, valcode.toUpperCase());
            pstmt.setDouble(4, Math.abs(amount));
            pstmt.setString(5, description);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public List<Transaction> getAllTransactions() {
        List<Transaction> list = new ArrayList<>();
        String sql = "SELECT id, date, type, valcode, amount, description FROM transactions ORDER BY date DESC, id DESC";

        try (Connection conn = DriverManager.getConnection(DataBaseHandler.DB_URL);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) list.add(mapRow(rs));
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public List<Transaction> getTransactionsByPeriod(LocalDate startDate, LocalDate endDate) {
        List<Transaction> list = new ArrayList<>();
        String sql = """
                SELECT id, date, type, valcode, amount, description 
                FROM transactions 
                WHERE date >= ? AND date <= ? 
                ORDER BY date DESC, id DESC
                """;

        try (Connection conn = DriverManager.getConnection(DataBaseHandler.DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, startDate.toString());
            pstmt.setString(2, endDate.toString());

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return list;
    }

    public Set<YearMonth> getMonthsWithTransactions() {
        Set<YearMonth> months = new TreeSet<>();
        String sql = "SELECT DISTINCT substr(date, 1, 7) AS ym FROM transactions";

        try (Connection conn = DriverManager.getConnection(DataBaseHandler.DB_URL);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) months.add(YearMonth.parse(rs.getString("ym")));
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return months;
    }

    public void updateTransaction(int id, LocalDate date, TransactionType type, String valcode, double amount, String description) {
        String sql = "UPDATE transactions SET date = ?, type = ?, valcode = ?, amount = ?, description = ? WHERE id = ?";

        try (Connection conn = DriverManager.getConnection(DataBaseHandler.DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, date.toString());
            pstmt.setString(2, type.name());
            pstmt.setString(3, valcode.toUpperCase());
            pstmt.setDouble(4, Math.abs(amount));
            pstmt.setString(5, description);
            pstmt.setInt(6, id);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public List<String> getAvailableCurrencies() {
        LinkedHashSet<String> currencies = new LinkedHashSet<>(SUPPORTED_CURRENCIES);
        String sql = "SELECT DISTINCT valcode FROM transactions ORDER BY valcode";

        try (Connection conn = DriverManager.getConnection(DataBaseHandler.DB_URL);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            while (rs.next()) currencies.add(rs.getString("valcode"));
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return new ArrayList<>(currencies);
    }

    public void deleteTransaction(int id) {
        String sql = "DELETE FROM transactions WHERE id = ?";
        try (Connection conn = DriverManager.getConnection(DataBaseHandler.DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            pstmt.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public double getBalanceByCurrency(String valcode) {
        String sql = """
                SELECT SUM(CASE WHEN type = 'INCOME' THEN amount ELSE -amount END) AS balance
                FROM transactions
                WHERE valcode = ?
                """;
        try (Connection conn = DriverManager.getConnection(DataBaseHandler.DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, valcode.toUpperCase());
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return rs.getDouble("balance");
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0.0;
    }

    private Transaction mapRow(ResultSet rs) throws SQLException {
        return new Transaction(
                rs.getInt("id"),
                LocalDate.parse(rs.getString("date")),
                TransactionType.valueOf(rs.getString("type")),
                rs.getString("valcode"),
                rs.getDouble("amount"),
                rs.getString("description")
        );
    }
}
