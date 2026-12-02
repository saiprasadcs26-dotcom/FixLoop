package com.fixloop.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/** Routes clean actor panel URLs to static HTML shells served directly by Spring Boot. */
@Controller
public class WebRoutesController {

    @GetMapping("/customer")
    public String customer() {
        return "forward:/customer.html";
    }

    @GetMapping("/technician")
    public String technician() {
        return "forward:/technician.html";
    }

    @GetMapping("/admin")
    public String admin() {
        return "forward:/admin.html";
    }
}
