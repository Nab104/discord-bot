package com.example;

import net.dv8tion.jda.api.events.interaction.command.SlashCommandInteractionEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import org.jetbrains.annotations.NotNull;

import java.util.concurrent.TimeUnit;

public class BotListener extends ListenerAdapter {

    @Override
    public void onSlashCommandInteraction(@NotNull SlashCommandInteractionEvent event) {
        String userId = event.getUser().getId();

        switch (event.getName()) {
            case "help":
                String helpMessage = "📘 Danh sach lenh:\n" +
                        "/help - Xem danh sach lenh\n" +
                        "/checkin - Diem danh nhan coin moi ngay\n" +
                        "/balance - Xem so du\n" +
                        "/work - Di lam nhan coin\n" +
                        "/top - Xem bang xep hang\n" +
                        "/profile - Xem profile\n" +
                        "/shop - Xem cua hang\n" +
                        "/inventory - Xem tui do\n" +
                        "/buy <item> - Mua vat pham\n" +
                        "/use <item> - Su dung vat pham\n" +
                        "/gamble <amount> - Danh bac coin";
                event.reply(helpMessage).queue();
                break;

            case "checkin":
                String checkinResult = UserService.checkin(userId);
                event.reply(event.getUser().getAsMention() + " " + checkinResult).queue();
                break;

            case "balance":
                int balance = UserService.getBalance(userId);
                event.reply(event.getUser().getAsMention() + " so du hien tai: " + balance + " coin.").queue();
                break;

            case "work":
                String workResult = UserService.work(userId);
                event.reply(event.getUser().getAsMention() + " " + workResult).queue();
                break;

            case "top":
                String topResult = UserService.getTopUsers();
                event.reply(topResult).queue();
                break;

            case "profile":
                String profileResult = UserService.getProfile(userId);
                event.reply(event.getUser().getAsMention() + "\n" + profileResult).queue();
                break;

            case "shop":
                event.reply(ShopService.getShopList()).queue();
                break;

            case "inventory":
                String inventoryResult = ShopService.getInventory(userId);
                event.reply(event.getUser().getAsMention() + "\n" + inventoryResult).queue();
                break;

            case "buy":
                String buyItem = event.getOption("item").getAsString();
                String buyResult = ShopService.buyItem(userId, buyItem);
                event.reply(event.getUser().getAsMention() + " " + buyResult).queue();
                break;

            case "use":
                event.deferReply().queue(); // QUAN TRỌNG

                new Thread(() -> {
                    try {
                        String useItem = event.getOption("item").getAsString();
                        String useResult = ShopService.useItem(userId, useItem);

                        event.getHook().sendMessage(
                                event.getUser().getAsMention() + " " + useResult).queue();

                    } catch (Exception e) {
                        e.printStackTrace();
                        event.getHook().sendMessage("❌ Loi: " + e.getMessage()).queue();
                    }
                }).start();

                break;

            case "gamble":
                int amount = event.getOption("amount").getAsInt();
                GambleResult result = UserService.gamble(userId, amount);

                if (result.getMessage().equals("So tien khong hop le.")
                        || result.getMessage().equals("Ban khong du tien de gamble.")
                        || result.getMessage().equals("Co loi xay ra khi gamble.")) {
                    event.reply(event.getUser().getAsMention() + " " + result.getMessage()).queue();
                    break;
                }

                event.reply("🎰 ❔ ❔ ❔").queue(hook -> hook.retrieveOriginal().queue(message -> message
                        .editMessage("🎰 " + result.getIcon1() + " ❔ ❔")
                        .queueAfter(700, TimeUnit.MILLISECONDS,
                                m1 -> m1.editMessage("🎰 " + result.getIcon1() + " " + result.getIcon2() + " ❔")
                                        .queueAfter(700, TimeUnit.MILLISECONDS, m2 -> m2.editMessage(
                                                event.getUser().getAsMention() + "\n" +
                                                        "🎰 " + result.getIcon1() + " " + result.getIcon2() + " "
                                                        + result.getIcon3() + "\n" +
                                                        result.getMessage())
                                                .queueAfter(700, TimeUnit.MILLISECONDS)))));
                break;
        }
    }
}