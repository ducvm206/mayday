package com.ducvm.mayday.repository;

import com.ducvm.mayday.entity.Notification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
	Page<Notification> findByAccount_IdAndDeletedAtIsNull(Long accountId, Pageable pageable);
}
