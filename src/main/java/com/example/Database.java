package com.example;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class Database {

    private static final String URL = "jdbc:sqlite:bot.db";

    public static Connection connect() throws SQLException {
        return DriverManager.getConnection(URL);
    }

        public static void initDatabase() {
        try (Connection conn = connect();
                Statement stmt = conn.createStatement()) {

            stmt.execute("CREATE TABLE IF NOT EXISTS users (" +
                    "user_id TEXT PRIMARY KEY, " +
                    "balance INTEGER NOT NULL DEFAULT 0, " +
                    "streak INTEGER NOT NULL DEFAULT 0, " +
                    "last_checkin TEXT, " +
                    "last_work TEXT, " +
                    "title TEXT, " +
                    "luck_buff INTEGER NOT NULL DEFAULT 0, " +
                    "work_buff INTEGER NOT NULL DEFAULT 0, " +
                    "reroll_count INTEGER NOT NULL DEFAULT 0, " +
                    "vip_active INTEGER NOT NULL DEFAULT 0, " +
                    "last_gamble_loss INTEGER NOT NULL DEFAULT 0, " +
                    "can_reroll INTEGER NOT NULL DEFAULT 0" +
                    ")");

            stmt.execute("CREATE TABLE IF NOT EXISTS inventory (" +
                    "user_id TEXT NOT NULL, " +
                    "item_id TEXT NOT NULL, " +
                    "quantity INTEGER NOT NULL DEFAULT 0, " +
                    "PRIMARY KEY (user_id, item_id)" +
                    ")");

            System.out.println("Database da san sang.");

        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}