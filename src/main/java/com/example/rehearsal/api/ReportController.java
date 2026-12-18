package com.example.rehearsal.api;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/** HTML pages (Thymeleaf). They only read data. */
@Controller
public class ReportController {
    private final RehearsalService service;

    public ReportController(RehearsalService service) {
        this.service = service;
    }

    @GetMapping("/")
    public String index(Model model) {
        model.addAttribute("runs", service.list());
        return "index";
    }

    @GetMapping("/reports/{id}")
    public String report(@PathVariable long id, Model model) {
        model.addAttribute("run", service.get(id));
        return "report";
    }
}
