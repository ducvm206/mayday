package com.ducvm.mayday.repository;

import com.ducvm.mayday.entity.AcuteMedicalRecord;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AcuteMedicalRecordRepository
		extends JpaRepository<AcuteMedicalRecord, Long> {
}
