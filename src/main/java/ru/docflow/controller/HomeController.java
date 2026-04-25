package ru.docflow.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@Controller
public class HomeController {

    @GetMapping("/")
    public String index() {
        // Корневой URL открывает React SPA, собранную в static/index.html.
        return "forward:/index.html";
    }

    @GetMapping("/favicon.ico")
    public ResponseEntity<Void> favicon() {
        return ResponseEntity.noContent().build();
    }

    @GetMapping({"/documents", "/upload", "/convert"})
    public String spaRoutes() {
        return "forward:/index.html";
    }

    @GetMapping({"/documents/{id}", "/documents/{id}/sign"})
    public String documentSpaRoutes(@PathVariable String id) {
        return "forward:/index.html";
    }
}
