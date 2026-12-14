package com.ducvm.mayday.repository;

import com.ducvm.mayday.entity.NotificationType;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationTypeRepository extends JpaRepository<NotificationType, String> {}
