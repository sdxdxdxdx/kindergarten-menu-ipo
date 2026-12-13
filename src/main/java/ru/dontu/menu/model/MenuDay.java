package ru.dontu.menu.model;

import jakarta.persistence.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Entity
@Table(name = "menu_days")
public class MenuDay {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "menu_date", nullable = false)
    private LocalDate menuDate;
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "group_id", nullable = false)
    private CareGroup group;
    @Column(nullable = false)
    private int portions;
    @OneToMany(mappedBy = "menu", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<MenuEntry> entries = new ArrayList<>();

    protected MenuDay() {}

    public MenuDay(LocalDate date, CareGroup group, int portions, Map<Slot, Dish> selection) {
        setHeader(date, group, portions);
        for (Slot slot : Slot.values()) {
            entries.add(new MenuEntry(this, slot, selection.get(slot)));
        }
    }

    public void revise(LocalDate date, CareGroup group, int portions, Map<Slot, Dish> selection) {
        setHeader(date, group, portions);
        for (MenuEntry entry : entries) {
            entry.changeDish(selection.get(entry.getSlot()));
        }
    }

    private void setHeader(LocalDate date, CareGroup group, int portions) {
        menuDate = date;
        this.group = group;
        this.portions = portions;
    }

    public Long getId() { return id; }
    public LocalDate getMenuDate() { return menuDate; }
    public CareGroup getGroup() { return group; }
    public int getPortions() { return portions; }
    public List<MenuEntry> getEntries() { return List.copyOf(entries); }
}
