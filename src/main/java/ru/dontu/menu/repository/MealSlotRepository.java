package ru.dontu.menu.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.dontu.menu.model.MealSlot;
import ru.dontu.menu.model.Slot;

import java.util.List;

public interface MealSlotRepository extends JpaRepository<MealSlot, Slot> {
    List<MealSlot> findAllByOrderByDisplayOrder();
}
