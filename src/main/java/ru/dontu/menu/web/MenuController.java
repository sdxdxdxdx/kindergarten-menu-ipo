package ru.dontu.menu.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import ru.dontu.menu.model.Slot;
import ru.dontu.menu.service.MenuForm;
import ru.dontu.menu.service.MenuRuleException;
import ru.dontu.menu.service.MenuService;
import ru.dontu.menu.service.MenuView;

import java.time.LocalDate;

@Controller
public class MenuController {
    private final MenuService menus;

    public MenuController(MenuService menus) {
        this.menus = menus;
    }

    @ModelAttribute("canEdit")
    boolean canEdit(HttpServletRequest request) {
        return request.isUserInRole("PLANNER");
    }

    @GetMapping("/")
    String home() {
        return "redirect:/menus";
    }

    @GetMapping("/login")
    String login() {
        return "login";
    }

    @GetMapping("/menus")
    String list(Model model) {
        model.addAttribute("menus", menus.list());
        return "list";
    }

    @GetMapping("/menus/{id}")
    String detail(@PathVariable long id, Model model) {
        model.addAttribute("menu", menus.get(id));
        return "detail";
    }

    @GetMapping("/menus/new")
    String openCreate(Model model) {
        model.addAttribute("menuForm", new MenuForm(LocalDate.now(), null, null, null, null, null, null));
        return editPage(null, model);
    }

    @GetMapping("/menus/{id}/edit")
    String openEdit(@PathVariable long id, Model model) {
        model.addAttribute("menuForm", menus.get(id).toForm());
        return editPage(id, model);
    }

    @PostMapping(value = {"/menus", "/menus/{id}"}, params = "action=suggest")
    String suggest(@PathVariable(required = false) Long id, @ModelAttribute("menuForm") MenuForm form,
                   BindingResult errors, Model model) {
        if (id != null) {
            menus.get(id);
        }
        if (form.date() == null && !errors.hasFieldErrors("date")) {
            errors.rejectValue("date", "required", "Укажите дату.");
        }
        if (form.groupId() == null && !errors.hasFieldErrors("groupId")) {
            errors.rejectValue("groupId", "required", "Выберите группу.");
        }
        if (!errors.hasErrors()) {
            try {
                MenuForm suggested = menus.suggest(form);
                model.asMap().remove(BindingResult.MODEL_KEY_PREFIX + "menuForm");
                model.addAttribute("menuForm", suggested);
                model.addAttribute("suggested", true);
            } catch (MenuRuleException exception) {
                reject(errors, exception);
            }
        }
        return editPage(id, model);
    }

    @PostMapping(value = {"/menus", "/menus/{id}"}, params = "action=save")
    String save(@PathVariable(required = false) Long id, @Valid @ModelAttribute("menuForm") MenuForm form,
                BindingResult errors, Model model, RedirectAttributes redirect) {
        if (errors.hasErrors()) {
            return editPage(id, model);
        }
        try {
            MenuView saved = id == null ? menus.create(form) : menus.update(id, form);
            redirect.addFlashAttribute("notice", id == null ? "Меню сохранено." : "Изменения сохранены.");
            return "redirect:/menus/" + saved.summary().id();
        } catch (MenuRuleException exception) {
            reject(errors, exception);
            return editPage(id, model);
        }
    }

    @PostMapping("/menus/{id}/delete")
    String delete(@PathVariable long id, RedirectAttributes redirect) {
        menus.delete(id);
        redirect.addFlashAttribute("notice", "Меню удалено.");
        return "redirect:/menus";
    }

    private String editPage(Long id, Model model) {
        model.addAttribute("menuId", id);
        model.addAttribute("groups", menus.groupOptions());
        model.addAttribute("dishes", menus.dishOptions());
        model.addAttribute("slots", Slot.values());
        return "form";
    }

    private static void reject(BindingResult errors, MenuRuleException exception) {
        errors.rejectValue(exception.getField(), "menu.rule", exception.getMessage());
    }
}
