package com.example.example1.service;

import com.example.example1.controller.ContactController;
import com.example.example1.model.Contact;
import lombok.extern.slf4j.Slf4j;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.context.annotation.ApplicationScope;
import org.springframework.web.context.annotation.RequestScope;
import org.springframework.web.context.annotation.SessionScope;

@Service
@Slf4j
public class ContactService {

    @org.springframework.beans.factory.annotation.Autowired
    private com.example.example1.repository.ContactRepository contactRepository;

    public ContactService() {
        System.out.println("contact service bean created!");
    }

    public boolean saveMessageDetails(Contact contact) {
        boolean isSaved = false;
        contact.setStatus("OPEN");
        Contact saved = contactRepository.save(contact);
        if (saved != null && saved.getContactId() > 0) {
            isSaved = true;
        }
        return isSaved;
    }
}
