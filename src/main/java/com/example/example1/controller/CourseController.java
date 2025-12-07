package com.example.example1.controller;

import com.example.example1.model.Course;
import com.example.example1.repository.CoursesRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.util.List;

@Controller
public class CourseController {

    @Autowired
    private CoursesRepository coursesRepository;

    @GetMapping("/courses")
    public String displayCourses(Model model) {
        List<Course> courses = coursesRepository.findAll();
        model.addAttribute("courses", courses);
        return "courses.html";
    }

    // Admin only - usually handled by security config but good to enforce here or
    // via service
}
