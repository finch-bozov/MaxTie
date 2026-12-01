package com.maxtie.repository;

import com.maxtie.entity.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

    Page<Notification> findByRecipientIdOrderByCreatedAtDesc(Long recipientId, Pageable pageable);

    long countByRecipientIdAndReadFlagFalse(Long recipientId);

    @Modifying
    @Query("update Notification n set n.readFlag = true where n.recipient.id = :recipientId and n.readFlag = false")
    int markAllRead(@Param("recipientId") Long recipientId);
}
