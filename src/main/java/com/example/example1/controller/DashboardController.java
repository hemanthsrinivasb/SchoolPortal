package com.example.example1.controller;

import com.example.example1.repository.PersonRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DashboardController {

    @GetMapping("/dashboard")
    public String displayDashboard(Model model, Authentication authentication) {
        model.addAttribute("username", authentication.getName());
        model.addAttribute("roles", authentication.getAuthorities().toString());
        // Mock Analytics Data for Chart.js
        model.addAttribute("attendanceData", java.util.Arrays.asList(90, 85, 95, 80, 88));
        model.addAttribute("examScores", java.util.Arrays.asList(75, 82, 78, 90, 85));
        return "dashboard.html";
    }
}
