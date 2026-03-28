package com.example;

public class ShopItem {
    private final String id;
    private final String name;
    private final int price;
    private final String description;
    private final boolean usable;

    public ShopItem(String id, String name, int price, String description, boolean usable) {
        this.id = id;
        this.name = name;
        this.price = price;
        this.description = description;
        this.usable = usable;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public int getPrice() {
        return price;
    }

    public String getDescription() {
        return description;
    }

    public boolean isUsable() {
        return usable;
    }
}