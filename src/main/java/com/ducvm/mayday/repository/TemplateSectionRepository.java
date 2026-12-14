package com.ducvm.mayday.repository;

import com.ducvm.mayday.entity.TemplateSection;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TemplateSectionRepository extends JpaRepository<TemplateSection, Long> {
	List<TemplateSection> findByTemplate_IdOrderByOrderAscIdAsc(Long templateId);
}
