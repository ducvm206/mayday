package com.ducvm.mayday.repository;

import com.ducvm.mayday.entity.MedicalFormType;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MedicalFormTypeRepository extends JpaRepository<MedicalFormType, String> {}
