package com.example.example1.service;

import com.example.example1.model.Contact;
import com.example.example1.repository.ContactRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
public class ContactService {

    private final ContactRepository contactRepository;
    private final EmailService emailService;

    public boolean saveMessageDetails(Contact contact) {
        contact.setStatus("OPEN");
        Contact saved = contactRepository.save(contact);
        if (saved != null && saved.getContactId() > 0) {
            emailService.sendContactConfirmation(contact.getEmail(), contact.getName(), contact.getSubject());
            emailService.sendAdminNotification(contact.getName(), contact.getSubject(), contact.getEmail());
            log.info("Contact message saved from {}", contact.getEmail());
            return true;
        }
        return false;
    }
}
