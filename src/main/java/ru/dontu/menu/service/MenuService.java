package ru.dontu.menu.service;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import ru.dontu.menu.model.*;
import ru.dontu.menu.repository.*;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
@Transactional(readOnly = true)
public class MenuService {
    private final MenuRepository menus;
    private final GroupRepository groups;
    private final DishRepository dishes;

    public MenuService(MenuRepository menus, GroupRepository groups, DishRepository dishes) {
        this.menus = menus;
        this.groups = groups;
        this.dishes = dishes;
    }

    public List<MenuSummary> list() {
        return menus.findAllByOrderByMenuDateDescIdDesc().stream().map(MenuService::summary).toList();
    }

    public MenuView get(long id) {
        return view(menus.findById(id).orElseThrow(MenuService::missingMenu));
    }

    public List<CareGroup> groupOptions() {
        return groups.findAllByOrderByName();
    }

    public Map<Slot, List<Dish>> dishOptions() {
        Map<Slot, List<Dish>> options = new EnumMap<>(Slot.class);
        for (Slot slot : Slot.values()) {
            options.put(slot, new ArrayList<>());
        }
        for (Dish dish : dishes.findAllByOrderById()) {
            options.get(dish.getSlot()).add(dish);
        }
        return options;
    }

    public MenuForm suggest(MenuForm form) {
        checkDate(form.date());
        CareGroup group = group(form.groupId());
        Map<Slot, Dish> selection = new EnumMap<>(Slot.class);
        for (var entry : dishOptions().entrySet()) {
            List<Dish> candidates = entry.getValue();
            if (candidates.isEmpty()) {
                throw new MenuRuleException(entry.getKey().getField(),
                        "Для этой позиции в справочнике нет блюд.");
            }
            int index = Math.floorMod(form.date().toEpochDay() + group.getId(), candidates.size());
            selection.put(entry.getKey(), candidates.get(index));
        }
        return form.withSelection(selection);
    }

    @Transactional
    public MenuView create(MenuForm form) {
        CareGroup group = validate(form, null);
        return save(new MenuDay(form.date(), group, form.portions(), selection(form)));
    }

    @Transactional
    public MenuView update(long id, MenuForm form) {
        MenuDay menu = menus.findLockedById(id).orElseThrow(MenuService::missingMenu);
        CareGroup group = validate(form, id);
        menu.revise(form.date(), group, form.portions(), selection(form));
        return save(menu);
    }

    @Transactional
    public void delete(long id) {
        MenuDay menu = menus.findLockedById(id).orElseThrow(MenuService::missingMenu);
        menus.delete(menu);
    }

    private CareGroup validate(MenuForm form, Long menuId) {
        checkDate(form.date());
        CareGroup group = group(form.groupId());
        boolean duplicate = menuId == null
                ? menus.existsByMenuDateAndGroupId(form.date(), group.getId())
                : menus.existsByMenuDateAndGroupIdAndIdNot(form.date(), group.getId(), menuId);
        if (duplicate) {
            throw duplicateMenu();
        }
        return group;
    }

    private static void checkDate(LocalDate date) {
        if (date == null || date.getYear() < 1900 || date.getYear() > 2100) {
            throw new MenuRuleException("date", "Укажите дату с 1900 по 2100 год.");
        }
    }

    private CareGroup group(Long groupId) {
        return groups.findById(groupId).orElseThrow(() -> new MenuRuleException(
                "groupId", "Выберите группу из списка."));
    }

    private Map<Slot, Dish> selection(MenuForm form) {
        Map<Slot, Dish> selection = new EnumMap<>(Slot.class);
        for (var entry : dishOptions().entrySet()) {
            Slot slot = entry.getKey();
            Dish dish = entry.getValue().stream()
                    .filter(candidate -> Objects.equals(candidate.getId(), form.dishId(slot)))
                    .findFirst().orElseThrow(() -> new MenuRuleException(
                            slot.getField(), "Выберите блюдо для этой позиции."));
            selection.put(slot, dish);
        }
        return selection;
    }

    private MenuView save(MenuDay menu) {
        try {
            return view(menus.saveAndFlush(menu));
        } catch (DataIntegrityViolationException exception) {
            String cause = exception.getMostSpecificCause().getMessage();
            if (cause != null && cause.contains("uq_menu_group_date")) {
                throw duplicateMenu();
            }
            throw exception;
        }
    }

    private static MenuRuleException duplicateMenu() {
        return new MenuRuleException("date", "На эту дату у выбранной группы уже есть меню.");
    }

    private static ResponseStatusException missingMenu() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Меню не найдено.");
    }

    private static MenuSummary summary(MenuDay menu) {
        CareGroup group = menu.getGroup();
        return new MenuSummary(menu.getId(), menu.getMenuDate(), group.getId(), group.getName(),
                group.getAgeBand(), menu.getPortions());
    }

    private static MenuView view(MenuDay menu) {
        List<MenuView.Line> lines = menu.getEntries().stream().sorted(Comparator.comparing(MenuEntry::getSlot))
                .map(entry -> new MenuView.Line(entry.getSlot(), entry.getDish().getId(), entry.getDish().getName(),
                        entry.getDish().getPortionGrams(), entry.getDish().getEnergyKcal())).toList();
        return new MenuView(summary(menu), lines);
    }
}
