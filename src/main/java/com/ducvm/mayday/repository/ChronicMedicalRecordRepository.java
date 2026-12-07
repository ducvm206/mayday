package com.ducvm.mayday.repository;

import com.ducvm.mayday.entity.ChronicMedicalRecord;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ChronicMedicalRecordRepository
		extends JpaRepository<ChronicMedicalRecord, Long> {

	Optional<ChronicMedicalRecord> findByIdAndPatient_Id(
			Long id,
			Long patientId
	);
}
