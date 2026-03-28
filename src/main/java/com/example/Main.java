package com.example;

import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.Commands;

public class Main {
    public static void main(String[] args) throws Exception {
        String token = System.getenv("DISCORD_TOKEN");
        if (token == null || token.isBlank()) {
            throw new RuntimeException("Thieu DISCORD_TOKEN (env)");
        }

        Database.initDatabase();

        JDA jda = JDABuilder.createDefault(token)
                .addEventListeners(new BotListener())
                .build();

        jda.awaitReady();

        jda.getGuilds().get(0).updateCommands()
                .addCommands(
                        Commands.slash("help", "Xem danh sach lenh"),
                        Commands.slash("checkin", "Diem danh nhan coin"),
                        Commands.slash("balance", "Xem so du hien tai"),
                        Commands.slash("work", "Di lam nhan coin"),
                        Commands.slash("top", "Xem bang xep hang"),
                        Commands.slash("profile", "Xem profile"),
                        Commands.slash("shop", "Xem cua hang"),
                        Commands.slash("inventory", "Xem tui do"),
                        Commands.slash("buy", "Mua vat pham")
                                .addOption(OptionType.STRING, "item", "Ten item", true),
                        Commands.slash("use", "Su dung vat pham")
                                .addOption(OptionType.STRING, "item", "Ten item", true),
                        Commands.slash("gamble", "Danh bac coin")
                                .addOption(OptionType.INTEGER, "amount", "So coin", true))
                .queue();

        System.out.println("Bot da online: " + jda.getSelfUser().getAsTag());
    }
}