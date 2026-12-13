package ru.dontu.menu.model;

import jakarta.persistence.*;

@Entity
@Table(name = "menu_entries")
public class MenuEntry {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "menu_id", nullable = false)
    private MenuDay menu;
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Slot slot;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "dish_id", nullable = false)
    private Dish dish;

    protected MenuEntry() {}

    MenuEntry(MenuDay menu, Slot slot, Dish dish) {
        this.menu = menu;
        this.slot = slot;
        this.dish = dish;
    }

    void changeDish(Dish dish) {
        this.dish = dish;
    }

    public Slot getSlot() { return slot; }
    public Dish getDish() { return dish; }
}
