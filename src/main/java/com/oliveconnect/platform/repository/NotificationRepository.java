package com.oliveconnect.platform.repository;

import com.oliveconnect.platform.entity.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface NotificationRepository extends MongoRepository<Notification, String> {
    Page<Notification> findByDestinataireIdOrderByDateCreationDesc(String destinataireId, Pageable pageable);
    Page<Notification> findByDestinataireIdAndLueOrderByDateCreationDesc(String destinataireId, boolean lue, Pageable pageable);
    List<Notification> findByDestinataireIdAndLueFalse(String destinataireId);
}
