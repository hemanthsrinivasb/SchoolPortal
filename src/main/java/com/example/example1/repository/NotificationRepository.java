package com.example.example1.repository;

import com.example.example1.model.Notification;
import com.example.example1.model.Person;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    List<Notification> findByRecipientAndReadFalseOrderBySentAtDesc(Person recipient);

    List<Notification> findByRecipientOrderBySentAtDesc(Person recipient);

    long countByRecipientAndReadFalse(Person recipient);
}
