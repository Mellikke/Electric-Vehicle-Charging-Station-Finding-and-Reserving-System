package com.example.backend.controller.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class SpaController {

    @GetMapping({"/", "/kayit", "/giris/**", "/panel/**"})
    public String forwardToReact() {
        return "forward:/index.html";
    }
}
