package MyAccountingProgram.database;

import java.sql.*;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

import MyAccountingProgram.handlers.DataBaseHandler;

public class CurrencyRateController {
    public CurrencyRateController() {
        String sql = """
                CREATE TABLE IF NOT EXISTS currency_rates (
                    valcode TEXT NOT NULL,
                    rate_date TEXT NOT NULL,
                    rate REAL NOT NULL,
                    PRIMARY KEY (valcode, rate_date)
                );
                """;
        try (Connection conn = DriverManager.getConnection(DataBaseHandler.DB_URL);
             Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public boolean isDateCached(String valcode, LocalDate date) {
        String sql = "SELECT 1 FROM currency_rates WHERE valcode = ? AND rate_date = ? LIMIT 1";
        try (Connection conn = DriverManager.getConnection(DataBaseHandler.DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, valcode);
            pstmt.setString(2, date.toString());
            try (ResultSet rs = pstmt.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    public void saveRates(String valcode, Map<LocalDate, Double> rates) {
        String insertSql = "INSERT OR IGNORE INTO currency_rates (valcode, rate_date, rate) VALUES (?, ?, ?)";

        try (Connection conn = DriverManager.getConnection(DataBaseHandler.DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(insertSql)) {
            conn.setAutoCommit(false);

            for (Map.Entry<LocalDate, Double> entry : rates.entrySet()) {
                pstmt.setString(1, valcode);
                pstmt.setString(2, entry.getKey().toString());
                pstmt.setDouble(3, entry.getValue());
                pstmt.addBatch();
            }

            pstmt.executeBatch();
            conn.commit();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public Map<LocalDate, Double> loadRange(String valcode, LocalDate startDate, LocalDate endDate) {
        Map<LocalDate, Double> result = new LinkedHashMap<>();
        String sql = """
                SELECT rate_date, rate FROM currency_rates
                WHERE valcode = ? AND rate_date >= ? AND rate_date <= ?
                ORDER BY rate_date ASC
                """;

        try (Connection conn = DriverManager.getConnection(DataBaseHandler.DB_URL);
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, valcode);
            pstmt.setString(2, startDate.toString());
            pstmt.setString(3, endDate.toString());

            try (ResultSet rs = pstmt.executeQuery()) {
                while (rs.next()) {
                    LocalDate date = LocalDate.parse(rs.getString("rate_date"));
                    double rate = rs.getDouble("rate");
                    result.put(date, rate);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return result;
    }
}
