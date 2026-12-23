package ru.dontu.menu.model;

public enum Slot {
    BREAKFAST("breakfastId"),
    LUNCH_SOUP("soupId"),
    LUNCH_MAIN("mainId"),
    SNACK("snackId");

    private final String field;

    Slot(String field) {
        this.field = field;
    }

    public String getField() { return field; }
}
