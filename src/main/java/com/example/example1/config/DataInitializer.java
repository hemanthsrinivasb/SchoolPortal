package com.example.example1.config;

import com.example.example1.model.Constants;
import com.example.example1.model.Holiday;
import com.example.example1.model.Person;
import com.example.example1.model.Roles;
import com.example.example1.repository.HolidayRepository;
import com.example.example1.repository.PersonRepository;
import com.example.example1.repository.RolesRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.List;

@Configuration
public class DataInitializer {

    @Bean
    public CommandLineRunner loadData(RolesRepository rolesRepository,
            PersonRepository personRepository,
            HolidayRepository holidayRepository,
            com.example.example1.repository.CoursesRepository coursesRepository,
            PasswordEncoder passwordEncoder) {
        return args -> {
            if (rolesRepository.count() == 0) {
                // Roles
                Roles adminRole = new Roles();
                adminRole.setRoleName(Constants.ADMIN_ROLE);
                rolesRepository.save(adminRole);

                Roles studentRole = new Roles();
                studentRole.setRoleName(Constants.STUDENT_ROLE);
                rolesRepository.save(studentRole);

                // Admin User
                Person admin = new Person();
                admin.setName("Admin");
                admin.setEmail("admin@school.com");
                admin.setMobileNumber("9999999999");
                admin.setPwd(passwordEncoder.encode("admin123"));
                admin.setConfirmPwd("admin123");
                admin.setConfirmEmail("admin@school.com");
                admin.setRoles(adminRole);
                personRepository.save(admin);

                // Holidays
                Holiday h1 = new Holiday();
                h1.setHolidayDay("Jan 1");
                h1.setReason("New Year");
                h1.setType(Holiday.Type.FEDERAL);
                holidayRepository.save(h1);

                Holiday h2 = new Holiday();
                h2.setHolidayDay("Oct 2");
                h2.setReason("Gandhi Jayanthi");
                h2.setType(Holiday.Type.FEDERAL);
                holidayRepository.save(h2);

                // Courses
                com.example.example1.model.Course c1 = new com.example.example1.model.Course();
                c1.setName("Rapid Spring Boot Application Development");
                c1.setFees("$500");
                coursesRepository.save(c1);

                com.example.example1.model.Course c2 = new com.example.example1.model.Course();
                c2.setName("Mastering Java 17");
                c2.setFees("$800");
                coursesRepository.save(c2);

                com.example.example1.model.Course c3 = new com.example.example1.model.Course();
                c3.setName("Angular 14 covering all the concepts");
                c3.setFees("$600");
                coursesRepository.save(c3);

                com.example.example1.model.Course c4 = new com.example.example1.model.Course();
                c4.setName("Python with Django for beginners");
                c4.setFees("$900");
                coursesRepository.save(c4);
            }
        };
    }
}
