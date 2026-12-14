package com.ducvm.mayday.repository;

import com.ducvm.mayday.entity.TemplateOption;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TemplateOptionRepository extends JpaRepository<TemplateOption, Long> {
	List<TemplateOption> findByQuestionIdOrderByOrderAscIdAsc(Long questionId);
}
