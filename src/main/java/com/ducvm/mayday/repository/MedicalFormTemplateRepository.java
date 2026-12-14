package com.ducvm.mayday.repository;

import com.ducvm.mayday.entity.MedicalFormTemplate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface MedicalFormTemplateRepository extends JpaRepository<MedicalFormTemplate, Long> {
	Optional<MedicalFormTemplate> findFirstByCodeOrderByVersionDesc(String code);
	List<MedicalFormTemplate> findByCodeOrderByVersionDesc(String code);
	boolean existsByCodeAndVersion(String code, Integer version);
	List<MedicalFormTemplate> findByStatusOrderByCodeAscVersionAsc(String status);
}
