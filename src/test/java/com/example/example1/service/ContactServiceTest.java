package com.example.example1.service;

import com.example.example1.model.Contact;
import com.example.example1.repository.ContactRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ContactServiceTest {

    @Mock private ContactRepository contactRepository;
    @Mock private EmailService emailService;

    private ContactService contactService;

    @BeforeEach
    void setUp() {
        contactService = new ContactService(contactRepository, emailService);
    }

    @Test
    void saveMessageDetails_setsStatusOpenAndReturnsTrueOnSuccess() {
        Contact input = new Contact();
        input.setName("Alice");
        input.setEmail("alice@example.com");
        input.setSubject("Enquiry");
        input.setMessage("Hello");
        input.setMobileNum("9876543210");

        Contact saved = new Contact();
        saved.setContactId(1);
        saved.setStatus("OPEN");
        when(contactRepository.save(any(Contact.class))).thenReturn(saved);

        boolean result = contactService.saveMessageDetails(input);

        assertThat(result).isTrue();
        assertThat(input.getStatus()).isEqualTo("OPEN");
        verify(contactRepository).save(input);
        verify(emailService).sendContactConfirmation("alice@example.com", "Alice", "Enquiry");
        verify(emailService).sendAdminNotification("Alice", "Enquiry", "alice@example.com");
    }

    @Test
    void saveMessageDetails_returnsFalseWhenSaveProducesZeroId() {
        Contact input = new Contact();
        input.setName("Bob");
        input.setEmail("bob@example.com");
        input.setSubject("Test");

        Contact saved = new Contact(); // contactId = 0 (default)
        when(contactRepository.save(any(Contact.class))).thenReturn(saved);

        boolean result = contactService.saveMessageDetails(input);

        assertThat(result).isFalse();
        verifyNoInteractions(emailService);
    }

    @Test
    void saveMessageDetails_setsStatusBeforeSaving() {
        Contact input = new Contact();
        input.setName("Carol");
        input.setEmail("carol@example.com");
        input.setSubject("Info");

        Contact saved = new Contact();
        saved.setContactId(5);
        when(contactRepository.save(any(Contact.class))).thenAnswer(inv -> {
            Contact c = inv.getArgument(0);
            assertThat(c.getStatus()).isEqualTo("OPEN");
            return saved;
        });

        contactService.saveMessageDetails(input);
        verify(contactRepository).save(input);
    }
}
