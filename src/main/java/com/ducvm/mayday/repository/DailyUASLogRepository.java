package com.ducvm.mayday.repository;

import com.ducvm.mayday.entity.DailyUASLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface DailyUASLogRepository
		extends JpaRepository<DailyUASLog, Long> {

	boolean existsByPatient_IdAndScoringDate(
			Long patientId,
			LocalDate scoringDate
	);

	List<DailyUASLog> findByPatient_IdOrderByScoringDateDesc(
			Long patientId
	);
}
