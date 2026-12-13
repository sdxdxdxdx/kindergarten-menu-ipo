package ru.dontu.menu.model;

import jakarta.persistence.*;

@Entity
@Table(name = "dishes")
public class Dish {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 120)
    private String name;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Slot slot;
    @Column(name = "portion_g", nullable = false)
    private int portionGrams;
    @Column(name = "energy_kcal", nullable = false)
    private int energyKcal;

    protected Dish() {}

    public Long getId() { return id; }
    public String getName() { return name; }
    public Slot getSlot() { return slot; }
    public int getPortionGrams() { return portionGrams; }
    public int getEnergyKcal() { return energyKcal; }
}
