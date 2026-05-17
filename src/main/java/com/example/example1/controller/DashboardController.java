package com.example.example1.controller;

import com.example.example1.repository.ContactRepository;
import com.example.example1.repository.CoursesRepository;
import com.example.example1.repository.HolidayRepository;
import com.example.example1.repository.PersonRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
@RequiredArgsConstructor
public class DashboardController {

    private final PersonRepository personRepository;
    private final CoursesRepository coursesRepository;
    private final ContactRepository contactRepository;
    private final HolidayRepository holidayRepository;

    @GetMapping("/dashboard")
    public String displayDashboard(Model model, Authentication authentication) {
        model.addAttribute("username", authentication.getName());
        model.addAttribute("roles", authentication.getAuthorities().toString());

        // Real DB stats
        model.addAttribute("totalStudents", personRepository.count());
        model.addAttribute("totalCourses", coursesRepository.count());
        model.addAttribute("totalHolidays", holidayRepository.count());
        model.addAttribute("openContacts",
                contactRepository.findByStatus("OPEN").spliterator().getExactSizeIfKnown());

        // Chart data from actual courses
        model.addAttribute("courseNames",
                coursesRepository.findByOrderByNameDesc().stream()
                        .map(c -> c.getName()).toList());

        // Keep attendance/exam score as placeholder (populated from Attendance entity via API)
        model.addAttribute("attendanceData", java.util.List.of(90, 85, 95, 80, 88));
        model.addAttribute("examScores", java.util.List.of(75, 82, 78, 90, 85));

        return "dashboard.html";
    }
}
