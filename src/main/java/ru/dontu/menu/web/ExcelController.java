package ru.dontu.menu.web;

import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import ru.dontu.menu.service.MenuExcelExporter;
import ru.dontu.menu.service.MenuService;

import java.io.IOException;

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

    @GetMapping("/menus/{id}/xlsx")
    ResponseEntity<byte[]> download(@PathVariable long id) throws IOException {
        var menu = menus.get(id);
        String filename = "menu-" + menu.summary().date() + "-" + menu.summary().groupId() + ".xlsx";
        return ResponseEntity.ok()
                .contentType(XLSX)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment().filename(filename).build().toString())
                .cacheControl(org.springframework.http.CacheControl.noStore())
                .body(exporter.export(menu));
    }
}
