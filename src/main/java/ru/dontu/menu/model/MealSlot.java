package ru.dontu.menu.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "meal_slots")
public class MealSlot {
    @Id
    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private Slot code;

    @Column(nullable = false, length = 40)
    private String label;

    @Column(name = "meal_name", nullable = false, length = 24)
    private String mealName;

    @Column(name = "display_order", nullable = false)
    private int displayOrder;

    protected MealSlot() {}

    public Slot getCode() { return code; }
    public String getLabel() { return label; }
    public String getMealName() { return mealName; }
    public int getDisplayOrder() { return displayOrder; }
    public String getField() { return code.getField(); }
}
