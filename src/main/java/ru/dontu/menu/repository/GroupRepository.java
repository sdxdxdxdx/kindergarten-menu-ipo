package ru.dontu.menu.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import ru.dontu.menu.model.CareGroup;

import java.util.List;

public interface GroupRepository extends JpaRepository<CareGroup, Long> {
    List<CareGroup> findAllByOrderByName();
}
