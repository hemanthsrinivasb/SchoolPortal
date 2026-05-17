package com.example.example1.service;

import com.example.example1.model.Constants;
import com.example.example1.model.Person;
import com.example.example1.model.Roles;
import com.example.example1.repository.PersonRepository;
import com.example.example1.repository.RolesRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PersonServiceTest {

    @Mock private PersonRepository personRepository;
    @Mock private RolesRepository rolesRepository;
    @InjectMocks private PersonService personService;

    private final PasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

    @BeforeEach
    void setUp() {
        personService = new PersonService();
        injectMocks();
    }

    private void injectMocks() {
        try {
            var repoField = PersonService.class.getDeclaredField("personRepository");
            repoField.setAccessible(true);
            repoField.set(personService, personRepository);

            var rolesField = PersonService.class.getDeclaredField("rolesRepository");
            rolesField.setAccessible(true);
            rolesField.set(personService, rolesRepository);

            var encoderField = PersonService.class.getDeclaredField("passwordEncoder");
            encoderField.setAccessible(true);
            encoderField.set(personService, passwordEncoder);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    void createNewPerson_savesWithStudentRoleAndEncodedPassword() {
        Roles studentRole = new Roles();
        studentRole.setRoleName(Constants.STUDENT_ROLE);
        when(rolesRepository.getByRoleName(Constants.STUDENT_ROLE)).thenReturn(studentRole);

        Person savedPerson = new Person();
        savedPerson.setPersonId(1);
        when(personRepository.save(any(Person.class))).thenReturn(savedPerson);

        Person input = new Person();
        input.setName("Test Student");
        input.setEmail("test@example.com");
        input.setPwd("plainPassword");
        input.setConfirmPwd("plainPassword");
        input.setConfirmEmail("test@example.com");
        input.setMobileNumber("9876543210");

        boolean result = personService.createNewPerson(input);

        assertThat(result).isTrue();
        verify(rolesRepository).getByRoleName(Constants.STUDENT_ROLE);
        verify(personRepository).save(any(Person.class));
        assertThat(input.getRoles()).isEqualTo(studentRole);
        assertThat(passwordEncoder.matches("plainPassword", input.getPwd())).isTrue();
    }

    @Test
    void createNewPerson_returnsFalseWhenSaveFails() {
        Roles studentRole = new Roles();
        studentRole.setRoleName(Constants.STUDENT_ROLE);
        when(rolesRepository.getByRoleName(Constants.STUDENT_ROLE)).thenReturn(studentRole);

        Person failedPerson = new Person(); // personId = 0 (default)
        when(personRepository.save(any(Person.class))).thenReturn(failedPerson);

        Person input = new Person();
        input.setName("Test");
        input.setEmail("test@example.com");
        input.setPwd("pw");
        input.setMobileNumber("1234567890");

        boolean result = personService.createNewPerson(input);

        assertThat(result).isFalse();
    }
}
