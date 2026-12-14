package com.ducvm.mayday.repository;

import com.ducvm.mayday.entity.TemplateQuestion;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface TemplateQuestionRepository extends JpaRepository<TemplateQuestion, Long> {
	List<TemplateQuestion> findBySection_IdOrderByOrderAscIdAsc(Long sectionId);
	Optional<TemplateQuestion> findByCode(String code);
	Optional<TemplateQuestion> findByCodeAndTemplateId(String code, Long templateId);
	boolean existsByTemplateIdAndCode(Long templateId, String code);
	List<TemplateQuestion> findByParentQuestionId(Long parentQuestionId);
}
