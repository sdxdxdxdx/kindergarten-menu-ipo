package ru.dontu.menu.service;

public class MenuRuleException extends RuntimeException {
    private final String field;

    public MenuRuleException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() { return field; }
}
