package com.ducvm.mayday.repository;

import com.ducvm.mayday.entity.ChronicMedicalRecord;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChronicMedicalRecordRepository
		extends JpaRepository<ChronicMedicalRecord, Long> {
}
