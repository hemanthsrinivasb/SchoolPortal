package com.example.example1.repository;

import com.example.example1.model.Faculty;
import com.example.example1.model.FacultyAvailability;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FacultyAvailabilityRepository extends JpaRepository<FacultyAvailability, Long> {
    List<FacultyAvailability> findByFaculty(Faculty faculty);
}
