package tr.slimemc.social.data;

import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.sql.*;
import java.time.LocalDate;
import java.util.UUID;
import java.util.concurrent.*;

public final class SqliteStore implements AutoCloseable {
    public record HintState(int dailyUsed, int bonus) {}
    private final String jdbcUrl;
    private final ExecutorService executor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "SlimeMC-SQLite"); t.setDaemon(true); return t;
    });

    public SqliteStore(JavaPlugin plugin, File file) throws SQLException {
        File parent = file.getParentFile();
        if (parent != null && !parent.exists() && !parent.mkdirs()) throw new SQLException("Veri klasörü oluşturulamadı.");
        jdbcUrl = "jdbc:sqlite:" + file.getAbsolutePath();
        try (Connection c = DriverManager.getConnection(jdbcUrl); Statement s = c.createStatement()) {
            s.executeUpdate("PRAGMA journal_mode=WAL");
            s.executeUpdate("CREATE TABLE IF NOT EXISTS player_hints(uuid TEXT PRIMARY KEY, daily_date TEXT NOT NULL, daily_used INTEGER NOT NULL DEFAULT 0, bonus INTEGER NOT NULL DEFAULT 0)");
        }
    }

    public CompletableFuture<HintState> getHintState(UUID uuid, LocalDate today) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection c = DriverManager.getConnection(jdbcUrl);
                 PreparedStatement p = c.prepareStatement("SELECT daily_date,daily_used,bonus FROM player_hints WHERE uuid=?")) {
                p.setString(1, uuid.toString());
                try (ResultSet rs = p.executeQuery()) {
                    if (!rs.next()) return new HintState(0, 0);
                    return new HintState(today.toString().equals(rs.getString(1)) ? rs.getInt(2) : 0, rs.getInt(3));
                }
            } catch (SQLException e) { throw new CompletionException(e); }
        }, executor);
    }

    public CompletableFuture<Boolean> consumeHint(UUID uuid, LocalDate today, int dailyLimit) {
        return CompletableFuture.supplyAsync(() -> {
            try (Connection c = DriverManager.getConnection(jdbcUrl)) {
                c.setAutoCommit(false);
                try {
                    int used = 0, bonus = 0; String date = null;
                    try (PreparedStatement p = c.prepareStatement("SELECT daily_date,daily_used,bonus FROM player_hints WHERE uuid=?")) {
                        p.setString(1, uuid.toString());
                        try (ResultSet rs = p.executeQuery()) { if (rs.next()) { date=rs.getString(1); used=rs.getInt(2); bonus=rs.getInt(3); } }
                    }
                    if (!today.toString().equals(date)) used = 0;
                    if (bonus > 0) bonus--; else if (used < dailyLimit) used++; else { c.rollback(); return false; }
                    try (PreparedStatement p = c.prepareStatement("INSERT INTO player_hints(uuid,daily_date,daily_used,bonus) VALUES(?,?,?,?) ON CONFLICT(uuid) DO UPDATE SET daily_date=excluded.daily_date,daily_used=excluded.daily_used,bonus=excluded.bonus")) {
                        p.setString(1, uuid.toString()); p.setString(2, today.toString()); p.setInt(3, used); p.setInt(4, bonus); p.executeUpdate();
                    }
                    c.commit(); return true;
                } catch (Exception e) { c.rollback(); throw new CompletionException(e); }
            } catch (Exception e) { throw new CompletionException(e); }
        }, executor);
    }

    public CompletableFuture<Void> grantBonus(UUID uuid, LocalDate today, int amount) {
        return CompletableFuture.runAsync(() -> {
            try (Connection c = DriverManager.getConnection(jdbcUrl);
                 PreparedStatement p = c.prepareStatement("INSERT INTO player_hints(uuid,daily_date,daily_used,bonus) VALUES(?,?,0,?) ON CONFLICT(uuid) DO UPDATE SET bonus=player_hints.bonus+excluded.bonus")) {
                p.setString(1, uuid.toString()); p.setString(2, today.toString()); p.setInt(3, amount); p.executeUpdate();
            } catch (SQLException e) { throw new CompletionException(e); }
        }, executor);
    }

    @Override public void close() {
        executor.shutdown();
        try { if (!executor.awaitTermination(5, TimeUnit.SECONDS)) executor.shutdownNow(); }
        catch (InterruptedException e) { executor.shutdownNow(); Thread.currentThread().interrupt(); }
    }
}
