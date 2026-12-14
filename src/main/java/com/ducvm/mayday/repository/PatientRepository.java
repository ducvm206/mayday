package com.ducvm.mayday.repository;

import com.ducvm.mayday.entity.Patient;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;

public interface PatientRepository extends JpaRepository<Patient, Long>, JpaSpecificationExecutor<Patient> {

	boolean existsByPhone(String phoneNumber);

	Patient findByPhone(String phoneNumber);

	@Query("""
	    SELECT MIN(h.firstVisitTime)
	    FROM MedicalRecord h
	    WHERE h.patientId = :patientId
	""")
		Instant findFirstVisit(@Param("patientId") Long patientId);
	
}
