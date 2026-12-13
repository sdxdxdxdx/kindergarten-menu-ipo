package ru.dontu.menu.service;

import ru.dontu.menu.model.Slot;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public record MenuView(MenuSummary summary, List<Line> lines) {
    public record Line(Slot slot, long dishId, String dishName, int portionGrams, int energyKcal) {}

    public int getTotalGrams() {
        return lines.stream().mapToInt(Line::portionGrams).sum();
    }

    public int getTotalEnergy() {
        return lines.stream().mapToInt(Line::energyKcal).sum();
    }

    public int getTotalBatchGrams() {
        return getTotalGrams() * summary.portions();
    }

    public MenuForm toForm() {
        Map<Slot, Long> ids = new EnumMap<>(Slot.class);
        for (Line line : lines) {
            ids.put(line.slot(), line.dishId());
        }
        return new MenuForm(summary.date(), summary.groupId(), summary.portions(), ids.get(Slot.BREAKFAST),
                ids.get(Slot.LUNCH_SOUP), ids.get(Slot.LUNCH_MAIN), ids.get(Slot.SNACK));
    }
}
