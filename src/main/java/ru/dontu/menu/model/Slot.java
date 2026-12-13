package ru.dontu.menu.model;

public enum Slot {
    BREAKFAST("Завтрак", "breakfastId"),
    LUNCH_SOUP("Обед: первое", "soupId"),
    LUNCH_MAIN("Обед: второе", "mainId"),
    SNACK("Полдник", "snackId");

    private final String label;
    private final String field;

    Slot(String label, String field) {
        this.label = label;
        this.field = field;
    }

    public String getLabel() { return label; }
    public String getField() { return field; }
}
