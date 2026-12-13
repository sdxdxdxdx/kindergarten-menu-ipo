package ru.dontu.menu.model;

import jakarta.persistence.*;

@Entity
@Table(name = "care_groups")
public class CareGroup {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false, length = 80)
    private String name;
    @Column(name = "age_band", nullable = false, length = 24)
    private String ageBand;

    protected CareGroup() {}

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getAgeBand() { return ageBand; }
}
