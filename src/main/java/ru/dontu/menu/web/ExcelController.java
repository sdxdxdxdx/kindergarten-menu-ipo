package ru.dontu.menu.web;

import org.springframework.http.CacheControl;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import ru.dontu.menu.model.Slot;
import ru.dontu.menu.service.MenuExcelExporter;
import ru.dontu.menu.service.MenuService;
import ru.dontu.menu.service.MenuSummary;

import java.io.IOException;
import java.util.Locale;

@Controller
public class ExcelController {
    private static final MediaType XLSX = MediaType.parseMediaType(
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final MenuService menus;
    private final MenuExcelExporter exporter;

    public ExcelController(MenuService menus, MenuExcelExporter exporter) {
        this.menus = menus;
        this.exporter = exporter;
    }

    @GetMapping("/reports")
    String reports(Model model) {
        model.addAttribute("slots", menus.slotOptions());
        model.addAttribute("menus", menus.list());
        return "reports";
    }

    @GetMapping("/reports/dishes")
    ResponseEntity<byte[]> dishes(@RequestParam Slot slot) throws IOException {
        return download("dishes-" + slot.name().toLowerCase(Locale.ROOT), exporter.dishList(menus.dishesForSlot(slot)));
    }

    @GetMapping("/reports/menu")
    ResponseEntity<byte[]> dailyMenu(@RequestParam long menuId) throws IOException {
        return downloadMenu(menuId);
    }

    @GetMapping("/menus/{id}/xlsx")
    ResponseEntity<byte[]> downloadMenu(@PathVariable long id) throws IOException {
        var menu = menus.get(id);
        return download(fileName("menu", menu.summary()), exporter.dailyMenu(menu));
    }

    @GetMapping("/reports/preparation")
    ResponseEntity<byte[]> preparation(@RequestParam long menuId) throws IOException {
        var menu = menus.get(menuId);
        return download(fileName("preparation", menu.summary()), exporter.preparationPlan(menu));
    }

    private static String fileName(String prefix, MenuSummary menu) {
        return prefix + "-" + menu.date() + "-" + menu.groupId();
    }

    private static ResponseEntity<byte[]> download(String filename, byte[] content) {
        return ResponseEntity.ok()
                .contentType(XLSX)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(filename + ".xlsx").build().toString())
                .cacheControl(CacheControl.noStore())
                .body(content);
    }
}
