package com.example;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

public class ShopService {
    private static final Random RANDOM = new Random();
    private static final Map<String, ShopItem> SHOP_ITEMS = new LinkedHashMap<>();

    static {
        SHOP_ITEMS.put("vip", new ShopItem("vip", "VIP mau me", 500, "Kich hoat trang thai VIP", true));
        SHOP_ITEMS.put("reroll", new ShopItem("reroll", "Ve doi van", 300, "Cuu 1 lan gamble thua", true));
        SHOP_ITEMS.put("mysterybox", new ShopItem("mysterybox", "Hop bi an", 200, "Mo ra phan thuong random", true));
        SHOP_ITEMS.put("tycoon", new ShopItem("tycoon", "Danh hieu dai gia", 1000, "Mo khoa title Dai Gia", true));
        SHOP_ITEMS.put("candy", new ShopItem("candy", "Keo may man", 150, "Tang may man cho 1 lan gamble", true));
        SHOP_ITEMS.put("coffee", new ShopItem("coffee", "Ca phe tang ca", 120, "Tang thuong cho 1 lan work", true));
    }

    public static String getShopList() {
        StringBuilder sb = new StringBuilder("🛒 Cua hang:\n");

        for (ShopItem item : SHOP_ITEMS.values()) {
            sb.append("- ")
                    .append(item.getId())
                    .append(" | ")
                    .append(item.getName())
                    .append(" | ")
                    .append(item.getPrice())
                    .append(" coin | ")
                    .append(item.getDescription())
                    .append("\n");
        }

        sb.append("\nDung: buy <item>");
        return sb.toString();
    }

    public static String buyItem(String userId, String itemId) {
        UserService.ensureUserExists(userId);

        ShopItem item = SHOP_ITEMS.get(itemId.toLowerCase());
        if (item == null) {
            return "Khong tim thay item nay trong shop.";
        }

        String selectUserSql = "SELECT balance FROM users WHERE user_id = ?";
        String updateBalanceSql = "UPDATE users SET balance = balance - ? WHERE user_id = ?";
        String upsertInventorySql = "INSERT INTO inventory (user_id, item_id, quantity) VALUES (?, ?, 1) " +
                "ON CONFLICT(user_id, item_id) DO UPDATE SET quantity = quantity + 1";

        try (Connection conn = Database.connect()) {
            conn.setAutoCommit(false);

            try (PreparedStatement selectStmt = conn.prepareStatement(selectUserSql)) {
                selectStmt.setString(1, userId);
                ResultSet rs = selectStmt.executeQuery();

                if (!rs.next()) {
                    conn.rollback();
                    return "Khong tim thay user.";
                }

                int balance = rs.getInt("balance");
                if (balance < item.getPrice()) {
                    conn.rollback();
                    return "Ban khong du coin de mua " + item.getName() + ".";
                }
            }

            try (PreparedStatement updateBalanceStmt = conn.prepareStatement(updateBalanceSql)) {
                updateBalanceStmt.setInt(1, item.getPrice());
                updateBalanceStmt.setString(2, userId);
                updateBalanceStmt.executeUpdate();
            }

            try (PreparedStatement inventoryStmt = conn.prepareStatement(upsertInventorySql)) {
                inventoryStmt.setString(1, userId);
                inventoryStmt.setString(2, item.getId());
                inventoryStmt.executeUpdate();
            }

            conn.commit();

            int newBalance = UserService.getBalance(userId);
            return "Ban da mua " + item.getName() + " voi gia " + item.getPrice() +
                    " coin. So du con lai: " + newBalance + " coin.";

        } catch (SQLException e) {
            e.printStackTrace();
            return "Co loi xay ra khi mua item.";
        }
    }

    public static String getInventory(String userId) {
        String sql = "SELECT item_id, quantity FROM inventory WHERE user_id = ? AND quantity > 0";
        StringBuilder sb = new StringBuilder("🎒 Inventory cua ban:\n");

        try (Connection conn = Database.connect();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, userId);
            ResultSet rs = stmt.executeQuery();

            boolean hasItem = false;
            while (rs.next()) {
                hasItem = true;
                String itemId = rs.getString("item_id");
                int quantity = rs.getInt("quantity");

                ShopItem item = SHOP_ITEMS.get(itemId);
                String itemName = item != null ? item.getName() : itemId;

                sb.append("- ")
                        .append(itemId)
                        .append(" | ")
                        .append(itemName)
                        .append(" x")
                        .append(quantity)
                        .append("\n");
            }

            if (!hasItem) {
                return "🎒 Inventory cua ban dang trong.";
            }

            return sb.toString();

        } catch (SQLException e) {
            e.printStackTrace();
            return "Co loi xay ra khi lay inventory.";
        }
    }

    public static String useItem(String userId, String itemId) {
        UserService.ensureUserExists(userId);

        itemId = itemId.toLowerCase();
        ShopItem item = SHOP_ITEMS.get(itemId);

        if (item == null) {
            return "Item nay khong ton tai.";
        }

        if (!hasItem(userId, itemId)) {
            return "Ban khong co item nay trong inventory.";
        }

        switch (itemId) {
            case "vip":
                decreaseItem(userId, itemId, 1);
                return activateVip(userId);

            case "reroll":
                return useReroll(userId, itemId);

            case "mysterybox":
                decreaseItem(userId, itemId, 1);
                return openMysteryBox(userId);

            case "tycoon":
                decreaseItem(userId, itemId, 1);
                return unlockTycoonTitle(userId);

            case "candy":
                decreaseItem(userId, itemId, 1);
                return addLuckBuff(userId);

            case "coffee":
                decreaseItem(userId, itemId, 1);
                return addWorkBuff(userId);

            default:
                return "Item nay chua su dung duoc.";
        }
    }

    private static boolean hasItem(String userId, String itemId) {
        String sql = "SELECT quantity FROM inventory WHERE user_id = ? AND item_id = ?";

        try (Connection conn = Database.connect();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, userId);
            stmt.setString(2, itemId);
            ResultSet rs = stmt.executeQuery();

            return rs.next() && rs.getInt("quantity") > 0;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    private static void decreaseItem(String userId, String itemId, int amount) {
        String sql = "UPDATE inventory SET quantity = quantity - ? WHERE user_id = ? AND item_id = ?";

        try (Connection conn = Database.connect();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, amount);
            stmt.setString(2, userId);
            stmt.setString(3, itemId);
            stmt.executeUpdate();

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private static String activateVip(String userId) {
        String sql = "UPDATE users SET vip_active = 1 WHERE user_id = ?";

        try (Connection conn = Database.connect();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, userId);
            stmt.executeUpdate();
            return "✨ Ban da kich hoat VIP mau me.";

        } catch (SQLException e) {
            e.printStackTrace();
            return "Khong the kich hoat VIP.";
        }
    }

    private static String addLuckBuff(String userId) {
        String sql = "UPDATE users SET luck_buff = luck_buff + 1 WHERE user_id = ?";

        try (Connection conn = Database.connect();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, userId);
            stmt.executeUpdate();
            return "🍀 Ban da an Keo may man. Lan gamble tiep theo se do xui hon.";

        } catch (SQLException e) {
            e.printStackTrace();
            return "Khong the su dung Keo may man.";
        }
    }

    private static String addWorkBuff(String userId) {
        String sql = "UPDATE users SET work_buff = work_buff + 1 WHERE user_id = ?";

        try (Connection conn = Database.connect();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, userId);
            stmt.executeUpdate();
            return "☕ Ban da uong Ca phe tang ca. Lan work tiep theo se duoc thuong them.";

        } catch (SQLException e) {
            e.printStackTrace();
            return "Khong the su dung Ca phe tang ca.";
        }
    }

    private static String unlockTycoonTitle(String userId) {
        String sql = "UPDATE users SET title = 'Dai Gia' WHERE user_id = ?";

        try (Connection conn = Database.connect();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, userId);
            stmt.executeUpdate();
            return "👑 Ban da mo khoa danh hieu Dai Gia.";

        } catch (SQLException e) {
            e.printStackTrace();
            return "Khong the mo khoa danh hieu.";
        }
    }

    private static String openMysteryBox(String userId) {
        int roll = RANDOM.nextInt(100);

        if (roll < 35) {
            return addCoins(userId, 50, "🎁 Ban mo Hop bi an va nhan duoc 50 coin.");
        } else if (roll < 60) {
            return addCoins(userId, 120, "🎁 Ban mo Hop bi an va nhan duoc 120 coin.");
        } else if (roll < 75) {
            return addCoins(userId, 300, "🎁 Ban mo Hop bi an va nhan duoc 300 coin.");
        } else if (roll < 85) {
            addItem(userId, "candy");
            return "🎁 Ban mo Hop bi an va nhan duoc 1 Keo may man.";
        } else if (roll < 95) {
            addItem(userId, "reroll");
            return "🎁 Ban mo Hop bi an va nhan duoc 1 Ve doi van.";
        } else {
            addItem(userId, "vip");
            return "🌈 Ban mo Hop bi an va nhan duoc 1 VIP mau me!";
        }
    }

    private static String addCoins(String userId, int amount, String message) {
        String sql = "UPDATE users SET balance = balance + ? WHERE user_id = ?";

        try (Connection conn = Database.connect();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setInt(1, amount);
            stmt.setString(2, userId);
            stmt.executeUpdate();

            int newBalance = UserService.getBalance(userId);
            return message + "\nSo du moi: " + newBalance + " coin.";

        } catch (SQLException e) {
            e.printStackTrace();
            return "Khong the cong coin.";
        }
    }

    private static void addItem(String userId, String itemId) {
        String sql = "INSERT INTO inventory (user_id, item_id, quantity) VALUES (?, ?, 1) " +
                "ON CONFLICT(user_id, item_id) DO UPDATE SET quantity = quantity + 1";

        try (Connection conn = Database.connect();
                PreparedStatement stmt = conn.prepareStatement(sql)) {

            stmt.setString(1, userId);
            stmt.setString(2, itemId);
            stmt.executeUpdate();

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private static String useReroll(String userId, String itemId) {
        String selectSql = "SELECT last_gamble_loss, can_reroll FROM users WHERE user_id = ?";
        String updateSql = "UPDATE users SET balance = balance + ?, last_gamble_loss = 0, can_reroll = 0 WHERE user_id = ?";
        String clearSql = "UPDATE users SET last_gamble_loss = 0, can_reroll = 0 WHERE user_id = ?";

        try (Connection conn = Database.connect();
                PreparedStatement selectStmt = conn.prepareStatement(selectSql)) {

            selectStmt.setString(1, userId);
            ResultSet rs = selectStmt.executeQuery();

            if (!rs.next()) {
                return "Khong tim thay user.";
            }

            int loss = rs.getInt("last_gamble_loss");
            int can = rs.getInt("can_reroll");

            if (can == 0 || loss <= 0) {
                return "Ban khong co van thua nao de reroll.";
            }

            // trừ item
            decreaseItem(userId, itemId, 1);

            boolean win = RANDOM.nextBoolean();

            if (win) {
                try (PreparedStatement updateStmt = conn.prepareStatement(updateSql)) {
                    updateStmt.setInt(1, loss);
                    updateStmt.setString(2, userId);
                    updateStmt.executeUpdate();
                }

                return "🔁 Ban da lat keo thanh cong!\n+ " + loss + " coin duoc hoan lai!";
            } else {
                try (PreparedStatement clearStmt = conn.prepareStatement(clearSql)) {
                    clearStmt.setString(1, userId);
                    clearStmt.executeUpdate();
                }

                return "🔁 Ban da reroll nhung van thua... (khong mat them coin)";
            }

        } catch (Exception e) {
            e.printStackTrace();
            return "❌ Loi reroll: " + e.getMessage();
        }
    }
}