package com.ducvm.mayday.repository;

import com.ducvm.mayday.entity.MedicalFormSubmission;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MedicalFormSubmissionRepository extends JpaRepository<MedicalFormSubmission, Long> {
	Optional<MedicalFormSubmission> findFirstByMedicalRecordIdOrderByIdDesc(Long medicalRecordId);
	List<MedicalFormSubmission> findByPatientIdOrderByCreatedAtDesc(Long patientId);
}
