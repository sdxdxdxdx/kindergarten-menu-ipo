package ru.dontu.menu.repository;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import ru.dontu.menu.model.MenuDay;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface MenuRepository extends JpaRepository<MenuDay, Long> {
    @EntityGraph(attributePaths = "group")
    List<MenuDay> findAllByOrderByMenuDateDescIdDesc();

    @EntityGraph(attributePaths = {"group", "entries", "entries.dish"})
    Optional<MenuDay> findOneById(long id);

    boolean existsByMenuDateAndGroupId(LocalDate date, Long groupId);
    boolean existsByMenuDateAndGroupIdAndIdNot(LocalDate date, Long groupId, Long menuId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select m from MenuDay m where m.id = :id")
    Optional<MenuDay> findLockedById(@Param("id") long id);
}
