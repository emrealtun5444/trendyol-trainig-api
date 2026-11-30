package com.trendyol.trainingapi.presentation;

import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller @Profile("demo")
public class DemoHomeController {
    @GetMapping("/") public String home() { return "forward:/demo/index.html"; }
}
