package ru.dontu.menu.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.dontu.menu.model.Dish;
import ru.dontu.menu.model.Slot;

import java.util.List;

public interface DishRepository extends JpaRepository<Dish, Long> {
    List<Dish> findAllByOrderById();
    List<Dish> findAllBySlotOrderByNameAscIdAsc(Slot slot);
}
