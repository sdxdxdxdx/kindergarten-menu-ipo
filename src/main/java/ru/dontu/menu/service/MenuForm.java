package ru.dontu.menu.service;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import org.springframework.format.annotation.DateTimeFormat;
import ru.dontu.menu.model.Dish;
import ru.dontu.menu.model.Slot;

import java.time.LocalDate;
import java.util.Map;

public record MenuForm(
        @NotNull(message = "Укажите дату.") @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
        @NotNull(message = "Выберите группу.") Long groupId,
        @NotNull(message = "Укажите количество порций.")
        @Min(value = 1, message = "Укажите от 1 до 100 порций.")
        @Max(value = 100, message = "Укажите от 1 до 100 порций.") Integer portions,
        @NotNull(message = "Выберите блюдо на завтрак.") Long breakfastId,
        @NotNull(message = "Выберите первое блюдо на обед.") Long soupId,
        @NotNull(message = "Выберите второе блюдо на обед.") Long mainId,
        @NotNull(message = "Выберите блюдо на полдник.") Long snackId
) {
    public Long dishId(Slot slot) {
        return switch (slot) {
            case BREAKFAST -> breakfastId;
            case LUNCH_SOUP -> soupId;
            case LUNCH_MAIN -> mainId;
            case SNACK -> snackId;
        };
    }

    public MenuForm withSelection(Map<Slot, Dish> dishes) {
        return new MenuForm(date, groupId, portions, dishes.get(Slot.BREAKFAST).getId(),
                dishes.get(Slot.LUNCH_SOUP).getId(), dishes.get(Slot.LUNCH_MAIN).getId(),
                dishes.get(Slot.SNACK).getId());
    }
}
