package com.ducvm.mayday.repository;

import com.ducvm.mayday.entity.MedicalRecord;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface MedicalRecordRepository
		extends JpaRepository<MedicalRecord, Long> {

	Page<MedicalRecord> findByStatus(
			String status,
			Pageable pageable
	);

	Page<MedicalRecord> findAllByStatusNot(String status, Pageable pageable);

	Page<MedicalRecord> findByStatusAndStatusNot(String status, String excludedStatus, Pageable pageable);

	List<MedicalRecord> findByPatientIdOrderByIdDesc(Long patientId);

	List<MedicalRecord> findByPatientIdAndStatusNotOrderByIdDesc(Long patientId, String status);

	@Lock(LockModeType.PESSIMISTIC_WRITE)
	@Query("""
            SELECT m
            FROM MedicalRecord m
            WHERE m.id = :id
            """)
	Optional<MedicalRecord> findByIdForUpdate(@Param("id") Long id);

	Optional<MedicalRecord> findByIdAndStatus(Long id, String status);

	Optional<MedicalRecord> findFirstByPatientIdAndRecordTypeAndStatusOrderByIdDesc(Long id, String chronicRecordType, String activeRecordStatus);

	Optional<MedicalRecord>
	findFirstByPatientIdAndFirstVisitTimeIsNotNullAndStatusNotOrderByFirstVisitTimeAsc(
			Long patientId, String status
	);
}
