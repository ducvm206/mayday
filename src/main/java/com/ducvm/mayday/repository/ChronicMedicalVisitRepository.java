package com.ducvm.mayday.repository;

import com.ducvm.mayday.entity.ChronicMedicalVisit;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChronicMedicalVisitRepository
		extends JpaRepository<ChronicMedicalVisit, Long> {
}
