package com.ducvm.mayday.repository;

import com.ducvm.mayday.entity.AcuteMedicalVisit;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AcuteMedicalVisitRepository
		extends JpaRepository<AcuteMedicalVisit, Long> {
}
