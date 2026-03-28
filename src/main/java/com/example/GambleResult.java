package com.example;

public class GambleResult {
    private final String icon1;
    private final String icon2;
    private final String icon3;
    private final boolean win;
    private final int amount;
    private final int newBalance;
    private final String message;

    public GambleResult(String icon1, String icon2, String icon3, boolean win, int amount, int newBalance,
            String message) {
        this.icon1 = icon1;
        this.icon2 = icon2;
        this.icon3 = icon3;
        this.win = win;
        this.amount = amount;
        this.newBalance = newBalance;
        this.message = message;
    }

    public String getIcon1() {
        return icon1;
    }

    public String getIcon2() {
        return icon2;
    }

    public String getIcon3() {
        return icon3;
    }

    public boolean isWin() {
        return win;
    }

    public int getAmount() {
        return amount;
    }

    public int getNewBalance() {
        return newBalance;
    }

    public String getMessage() {
        return message;
    }
}