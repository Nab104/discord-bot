package com.example;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Random;

public class UserService {
    private static final Random RANDOM = new Random();

    public static void ensureUserExists(String userId) {
        String sql = "INSERT OR IGNORE INTO users (user_id, balance, streak, luck_buff, work_buff, reroll_count, vip_active) "
                +
                "VALUES (?, 0, 0, 0, 0, 0, 0)";

        try (Connection conn = Database.connect();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, userId);
            stmt.executeUpdate();

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public static String checkin(String userId) {
        ensureUserExists(userId);

        String today = LocalDate.now().toString();

        String selectSql = "SELECT balance, last_checkin, streak FROM users WHERE user_id = ?";
        String updateSql = "UPDATE users SET balance = ?, last_checkin = ?, streak = ? WHERE user_id = ?";

        try (Connection conn = Database.connect();
                PreparedStatement selectStmt = conn.prepareStatement(selectSql)) {

            selectStmt.setString(1, userId);
            ResultSet rs = selectStmt.executeQuery();

            if (rs.next()) {
                int balance = rs.getInt("balance");
                String lastCheckin = rs.getString("last_checkin");
                int streak = rs.getInt("streak");

                if (today.equals(lastCheckin)) {
                    return "Ban da checkin hom nay roi. So du hien tai: " + balance + " coin.";
                }

                int newStreak;
                if (lastCheckin != null && LocalDate.parse(lastCheckin).plusDays(1).toString().equals(today)) {
                    newStreak = streak + 1;
                } else {
                    newStreak = 1;
                }

                int reward = 100 + ((newStreak - 1) / 3) * 20;
                int newBalance = balance + reward;

                try (PreparedStatement updateStmt = conn.prepareStatement(updateSql)) {
                    updateStmt.setInt(1, newBalance);
                    updateStmt.setString(2, today);
                    updateStmt.setInt(3, newStreak);
                    updateStmt.setString(4, userId);
                    updateStmt.executeUpdate();
                }

                return "Checkin thanh cong. Ban nhan " + reward +
                        " coin. Streak hien tai: " + newStreak +
                        " ngay. So du moi: " + newBalance + " coin.";
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return "Co loi xay ra khi checkin.";
    }

    public static int getBalance(String userId) {
        ensureUserExists(userId);

        String sql = "SELECT balance FROM users WHERE user_id = ?";

        try (Connection conn = Database.connect();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, userId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                return rs.getInt("balance");
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        return 0;
    }

    public static String work(String userId) {
        ensureUserExists(userId);

        String selectSql = "SELECT balance, last_work, work_buff FROM users WHERE user_id = ?";
        String updateSql = "UPDATE users SET balance = ?, last_work = ?, work_buff = ? WHERE user_id = ?";

        LocalDateTime now = LocalDateTime.now();

        try (Connection conn = Database.connect();
                PreparedStatement selectStmt = conn.prepareStatement(selectSql)) {

            selectStmt.setString(1, userId);
            ResultSet rs = selectStmt.executeQuery();

            if (rs.next()) {
                int balance = rs.getInt("balance");
                String lastWork = rs.getString("last_work");
                int workBuff = rs.getInt("work_buff");

                if (lastWork != null) {
                    LocalDateTime lastWorkTime = LocalDateTime.parse(lastWork);
                    Duration duration = Duration.between(lastWorkTime, now);

                    if (duration.toHours() < 1) {
                        long minutesLeft = 60 - duration.toMinutes();
                        return "Ban vua di lam xong. Hay quay lai sau " + minutesLeft + " phut.";
                    }
                }

                int reward = RANDOM.nextInt(151) + 50;

                if (workBuff > 0) {
                    reward += 100;
                    workBuff = 0;
                }

                int newBalance = balance + reward;

                try (PreparedStatement updateStmt = conn.prepareStatement(updateSql)) {
                    updateStmt.setInt(1, newBalance);
                    updateStmt.setString(2, now.toString());
                    updateStmt.setInt(3, workBuff);
                    updateStmt.setString(4, userId);
                    updateStmt.executeUpdate();
                }

                String[] jobs = {
                        "phuc vu quan cafe",
                        "ship do an dem",
                        "lam gia su",
                        "phat to roi",
                        "ban tra sua",
                        "code thue"
                };

                String job = jobs[RANDOM.nextInt(jobs.length)];

                return "Ban vua " + job + " va nhan duoc " + reward +
                        " coin. So du moi: " + newBalance + " coin.";
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return "Co loi xay ra khi work.";
    }

    public static String getTopUsers() {
        String sql = "SELECT user_id, balance FROM users ORDER BY balance DESC LIMIT 10";
        StringBuilder result = new StringBuilder("Top 10 dai gia:\n");

        try (Connection conn = Database.connect();
                PreparedStatement stmt = conn.prepareStatement(sql);
                ResultSet rs = stmt.executeQuery()) {

            int rank = 1;
            boolean hasData = false;

            while (rs.next()) {
                hasData = true;
                String userId = rs.getString("user_id");
                int balance = rs.getInt("balance");

                result.append(rank)
                        .append(". <@")
                        .append(userId)
                        .append("> - ")
                        .append(balance)
                        .append(" coin\n");

                rank++;
            }

            if (!hasData) {
                return "Chua co du lieu bang xep hang.";
            }

            return result.toString();

        } catch (SQLException e) {
            e.printStackTrace();
            return "Co loi xay ra khi lay leaderboard.";
        }
    }

    public static GambleResult gamble(String userId, int amount) {
        ensureUserExists(userId);

        if (amount <= 0) {
            return new GambleResult("❌", "❌", "❌", false, amount, 0, "So tien khong hop le.");
        }

        String selectSql = "SELECT balance, luck_buff FROM users WHERE user_id = ?";
        String updateSql = "UPDATE users SET balance = ?, luck_buff = ?, last_gamble_loss = ?, can_reroll = ? WHERE user_id = ?";

        try (Connection conn = Database.connect();
                PreparedStatement selectStmt = conn.prepareStatement(selectSql)) {

            selectStmt.setString(1, userId);
            ResultSet rs = selectStmt.executeQuery();

            if (rs.next()) {
                int balance = rs.getInt("balance");
                int luckBuff = rs.getInt("luck_buff");

                if (balance < amount) {
                    return new GambleResult("💸", "💸", "💸", false, amount, balance, "Ban khong du tien de gamble.");
                }

                String[] icons = { "🍒", "🍋", "🍉", "💎", "7️⃣" };
                String a = icons[RANDOM.nextInt(icons.length)];
                String b = icons[RANDOM.nextInt(icons.length)];
                String c = icons[RANDOM.nextInt(icons.length)];

                boolean threeSame = a.equals(b) && b.equals(c);
                boolean twoSame = a.equals(b) || a.equals(c) || b.equals(c);

                if (!threeSame && !twoSame && luckBuff > 0) {
                    if (RANDOM.nextBoolean()) {
                        c = a;
                        twoSame = true;
                    }
                    luckBuff = 0;
                }

                int newBalance;
                String resultMessage;
                boolean win;
                int lastGambleLoss = 0;
                int canReroll = 0;

                if (threeSame) {
                    int reward = amount * 3;
                    newBalance = balance + reward;
                    resultMessage = "💥 JACKPOT! +" + reward + " coin\nSo du: " + newBalance;
                    win = true;
                } else if (twoSame) {
                    int reward = amount;
                    newBalance = balance + reward;
                    resultMessage = "🎉 Ban THANG! +" + reward + " coin\nSo du: " + newBalance;
                    win = true;
                } else {
                    newBalance = balance - amount;
                    resultMessage = "💀 Ban THUA! -" + amount + " coin\nSo du: " + newBalance +
                            "\nBan co the dung /use reroll de choi lai van nay.";
                    win = false;
                    lastGambleLoss = amount;
                    canReroll = 1;
                }

                try (PreparedStatement updateStmt = conn.prepareStatement(updateSql)) {
                    updateStmt.setInt(1, newBalance);
                    updateStmt.setInt(2, luckBuff);
                    updateStmt.setInt(3, lastGambleLoss);
                    updateStmt.setInt(4, canReroll);
                    updateStmt.setString(5, userId);
                    updateStmt.executeUpdate();
                }

                return new GambleResult(a, b, c, win, amount, newBalance, resultMessage);
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return new GambleResult("⚠️", "⚠️", "⚠️", false, amount, 0, "Co loi xay ra khi gamble.");
    }

    public static String getProfile(String userId) {
        ensureUserExists(userId);

        String sql = "SELECT balance, streak, title, luck_buff, work_buff, reroll_count, vip_active FROM users WHERE user_id = ?";

        try (Connection conn = Database.connect();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, userId);
            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                int balance = rs.getInt("balance");
                int streak = rs.getInt("streak");
                String title = rs.getString("title");
                int luckBuff = rs.getInt("luck_buff");
                int workBuff = rs.getInt("work_buff");
                int rerollCount = rs.getInt("reroll_count");
                int vipActive = rs.getInt("vip_active");

                if (title == null || title.isBlank()) {
                    title = "Chua co";
                }

                return "👤 Profile\n" +
                        "💰 Coin: " + balance + "\n" +
                        "🔥 Streak: " + streak + "\n" +
                        "🏷️ Title: " + title + "\n" +
                        "🍀 Luck buff: " + luckBuff + "\n" +
                        "☕ Work buff: " + workBuff + "\n" +
                        "🔁 Ve doi van: " + rerollCount + "\n" +
                        "✨ VIP: " + (vipActive == 1 ? "Da kich hoat" : "Chua");
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return "Khong the lay profile.";
    }
}