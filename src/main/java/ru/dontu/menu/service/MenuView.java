package ru.dontu.menu.service;

import ru.dontu.menu.model.Slot;

import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static java.util.stream.Collectors.groupingBy;
import static java.util.stream.Collectors.toList;

public record MenuView(MenuSummary summary, List<Line> lines) {
    public record Line(Slot slot, String slotLabel, String mealName, long dishId, String dishName,
                       int portionGrams, int energyKcal) {
        public long batchGrams(int portions) {
            return (long) portionGrams * portions;
        }
    }

    public Map<String, List<Line>> byMeal() {
        return lines.stream().collect(groupingBy(Line::mealName, LinkedHashMap::new, toList()));
    }

    public long getTotalGrams() {
        return lines.stream().mapToLong(Line::portionGrams).sum();
    }

    public long getTotalEnergy() {
        return lines.stream().mapToLong(Line::energyKcal).sum();
    }

    public long getTotalBatchGrams() {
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
