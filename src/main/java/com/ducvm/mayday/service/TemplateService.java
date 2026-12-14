package com.ducvm.mayday.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.ducvm.mayday.entity.*;
import com.ducvm.mayday.enums.ResponseCode;
import com.ducvm.mayday.exception.ApiException;
import com.ducvm.mayday.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.util.*;
import java.util.regex.Pattern;

/** Template API backed by the current JPA model and PostgreSQL lifecycle constraints. */
@Service
@RequiredArgsConstructor
@Transactional
public class TemplateService {
	private static final Pattern CODE = Pattern.compile("^[A-Z0-9_]{1,50}$");
	private static final Set<String> API_TYPES = Set.of("text", "textarea", "number", "date", "radio", "checkbox", "select");
	private static final Set<String> FILLED_BY = Set.of("patient", "doctor", "patdoc");

	private final MedicalFormTemplateRepository templateRepository;
	private final MedicalFormTypeRepository typeRepository;
	private final TemplateSectionRepository sectionRepository;
	private final TemplateQuestionRepository questionRepository;
	private final TemplateOptionRepository optionRepository;
	private final ObjectMapper objectMapper;
	private final EntityManager entityManager;

	@Transactional(readOnly = true)
	public Map<String, Object> list(int page, int limit) {
		if (page < 1 || limit < 1 || limit > 100) invalid();
		var pageable = PageRequest.of(page - 1, limit, Sort.by("code").ascending().and(Sort.by("version").ascending()));
		var result = templateRepository.findAll(pageable);
		return Map.of("items", result.getContent().stream().map(this::templateView).toList(), "total", result.getTotalElements());
	}

	public Map<String, Object> create(Map<String, Object> body, Long creatorPersonId) {
		String code = requiredText(body, "code_template", 50);
		validateCode(code);
		String name = requiredText(body, "name", 200);
		String description = optionalText(body, "description", 500);
		validateVersion(body.get("version"));
		if (body.containsKey("is_active")) booleanString(body.get("is_active"), "is_active");

		MedicalFormType type = resolveType(optionalText(body, "template_type", 30));
		List<MedicalFormTemplate> versions = templateRepository.findByCodeOrderByVersionDesc(code);
		int nextVersion = versions.isEmpty() ? 1 : versions.get(0).getVersion() + 1;
		MedicalFormTemplate template = new MedicalFormTemplate();
		template.setCode(code);
		template.setVersion(nextVersion);
		template.setTemplateType(type);
		template.setName(name);
		template.setDescription(description);
		template.setStatus("NHAP");
		template.setCreatedByPersonId(creatorPersonId);
		try {
			return templateView(templateRepository.saveAndFlush(template));
		} catch (DataIntegrityViolationException e) {
			throw new ApiException(ResponseCode.USER_EXISTED);
		}
	}

	@Transactional(readOnly = true)
	public Map<String, Object> detail(String code) {
		MedicalFormTemplate template = requireTemplate(code);
		Map<String, Object> result = templateView(template);
		List<Map<String, Object>> sections = sectionRepository
				.findByTemplate_IdOrderByOrderAscIdAsc(template.getId()).stream()
				.map(this::sectionView).toList();
		result.put("sections", sections);
		return result;
	}

	public Map<String, Object> updateTemplate(String code, Map<String, Object> body) {
		MedicalFormTemplate template = requireTemplate(code);
		if (body == null || body.isEmpty()) missing();
		if (body.containsKey("name")) template.setName(requiredText(body, "name", 200));
		if (body.containsKey("description")) template.setDescription(optionalText(body, "description", 500));
		// Identity, version, type, ownership and timestamps are intentionally not mass assignable.
		try {
			return templateView(templateRepository.saveAndFlush(template));
		} catch (DataIntegrityViolationException e) {
			throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
		}
	}

	public void deleteTemplate(String code) {
		MedicalFormTemplate template = requireTemplate(code);
		try {
			templateRepository.delete(template);
			templateRepository.flush();
		} catch (DataIntegrityViolationException e) {
			throw new ApiException(ResponseCode.NOT_ACCESS);
		}
	}

	public Map<String, Object> setPublished(String code, boolean published) {
		MedicalFormTemplate template = requireTemplate(code);
		if (published && "NHAP".equals(template.getStatus())) {
			entityManager.createNativeQuery("SELECT public.fn_phat_hanh_mau(:id)")
					.setParameter("id", template.getId()).getSingleResult();
		} else if (published && "NGUNG_DUNG".equals(template.getStatus())) {
			template.setStatus("DANG_DUNG");
		} else if (!published && "DANG_DUNG".equals(template.getStatus())) {
			template.setStatus("NGUNG_DUNG");
		}
		entityManager.flush();
		return templateView(templateRepository.findById(template.getId()).orElseThrow());
	}

	public Map<String, Object> createSection(String code, Map<String, Object> body) {
		MedicalFormTemplate template = requireTemplate(code);
		String title = requiredText(body, "title", 200);
		int order = requiredIntegerString(body, "order", 1, Integer.MAX_VALUE);
		validateSectionFlags(body);
		TemplateSection section = new TemplateSection();
		section.setTemplate(template);
		section.setTitle(title);
		section.setOrder(order);
		section.setDescription(optionalText(body, "description", 1000));
		try {
			return sectionView(sectionRepository.saveAndFlush(section));
		} catch (DataIntegrityViolationException e) {
			throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
		}
	}

	public Map<String, Object> updateSection(Long id, Map<String, Object> body) {
		TemplateSection section = requireSection(id);
		if (body == null || body.isEmpty()) missing();
		if (body.containsKey("title")) section.setTitle(requiredText(body, "title", 200));
		if (body.containsKey("order")) section.setOrder(requiredIntegerString(body, "order", 1, Integer.MAX_VALUE));
		if (body.containsKey("description")) section.setDescription(optionalText(body, "description", 1000));
		validateSectionFlags(body);
		try {
			return sectionView(sectionRepository.saveAndFlush(section));
		} catch (DataIntegrityViolationException e) {
			throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
		}
	}

	public void deleteSection(Long id) {
		sectionRepository.delete(requireSection(id));
		sectionRepository.flush();
	}

	public Map<String, Object> createQuestion(Long sectionId, Map<String, Object> body) {
		TemplateSection section = requireSection(sectionId);
		String code = requiredText(body, "question_id", 50);
		validateCode(code);
		String text = requiredText(body, "question_text", 500);
		String apiType = requiredText(body, "type_question", 20);
		if (!API_TYPES.contains(apiType)) invalid();
		String dbType = toDatabaseType(apiType);
		int order = requiredIntegerString(body, "order", 1, Integer.MAX_VALUE);
		boolean required = body.containsKey("is_required") ? booleanString(body.get("is_required"), "is_required") : true;
		Long parentId = resolveParent(body.get("parent_question_id"), section.getTemplate().getId());
		JsonNode condition = parseCondition(body.get("show_if_answer"));
		if (condition != null && parentId == null) parentId = inferParent(condition, section.getTemplate().getId());
		List<Map<String, Object>> options = parseOptions(body.get("options"));
		boolean choice = isChoice(apiType);
		if (choice && options.isEmpty()) invalid();
		if (!choice && body.containsKey("options")) invalid();
		validateOptionalQuestionFields(body);

		TemplateQuestion question = new TemplateQuestion();
		question.setSection(section);
		question.setCode(code);
		question.setText(text);
		question.setType(dbType);
		question.setRequired(required);
		question.setOrder(order);
		question.setUnit(optionalText(body, "unit", 30));
		question.setMinimum(optionalDecimal(body, "min_value"));
		question.setMaximum(optionalDecimal(body, "max_value"));
		question.setParentQuestionId(parentId);
		question.setDisplayCondition(condition);
		try {
			TemplateQuestion saved = questionRepository.saveAndFlush(question);
			for (Map<String, Object> optionBody : options) {
				TemplateOption option = new TemplateOption();
				option.setQuestionId(saved.getId());
				option.setQuestionType(dbType);
				option.setCode(((String) optionBody.get("option_value")).toUpperCase(Locale.ROOT));
				option.setText((String) optionBody.get("option_text"));
				option.setOrder((Integer) optionBody.get("order"));
				optionRepository.save(option);
			}
			optionRepository.flush();
			return questionView(questionRepository.findById(saved.getId()).orElseThrow());
		} catch (DataIntegrityViolationException e) {
			throw new ApiException(ResponseCode.USER_EXISTED);
		}
	}

	public Map<String, Object> updateQuestion(String code, Map<String, Object> body) {
		TemplateQuestion question = requireQuestion(code);
		if (body == null || body.isEmpty()) missing();
		if (body.containsKey("question_text")) question.setText(requiredText(body, "question_text", 500));
		if (body.containsKey("order")) question.setOrder(requiredIntegerString(body, "order", 1, Integer.MAX_VALUE));
		if (body.containsKey("unit")) question.setUnit(optionalText(body, "unit", 30));
		if (body.containsKey("min_value")) question.setMinimum(optionalDecimal(body, "min_value"));
		if (body.containsKey("max_value")) question.setMaximum(optionalDecimal(body, "max_value"));
		if (body.containsKey("is_required")) question.setRequired(booleanString(body.get("is_required"), "is_required"));
		if (body.containsKey("show_if_answer")) question.setDisplayCondition(parseCondition(body.get("show_if_answer")));
		if (body.containsKey("parent_question_id")) question.setParentQuestionId(resolveParent(body.get("parent_question_id"), question.getSection().getTemplate().getId()));
		validateOptionalQuestionFields(body);
		try {
			TemplateQuestion saved = questionRepository.saveAndFlush(question);
			if (body.containsKey("options")) replaceOptions(saved, parseOptions(body.get("options")));
			return questionView(questionRepository.findById(saved.getId()).orElseThrow());
		} catch (DataIntegrityViolationException e) {
			throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
		}
	}

	public void deleteQuestion(String code) {
		TemplateQuestion question = requireQuestion(code);
		List<TemplateQuestion> children = questionRepository.findAll().stream()
				.filter(candidate -> Objects.equals(candidate.getParentQuestionId(), question.getId())).toList();
		for (TemplateQuestion child : children) {
			child.setParentQuestionId(null);
			child.setDisplayCondition(null);
		}
		questionRepository.saveAll(children);
		questionRepository.flush();
		questionRepository.delete(question);
		questionRepository.flush();
	}

	private Map<String, Object> templateView(MedicalFormTemplate template) {
		Map<String, Object> out = new LinkedHashMap<>();
		out.put("template_id", template.getId());
		out.put("code_template", template.getCode());
		out.put("name", template.getName());
		out.put("description", template.getDescription());
		out.put("version", template.getVersion() + ".0");
		out.put("is_active", "DANG_DUNG".equals(template.getStatus()) ? "1" : "0");
		out.put("status", template.getStatus());
		out.put("created_at", template.getCreatedAt());
		out.put("updated_at", template.getUpdatedAt());
		return out;
	}

	private Map<String, Object> sectionView(TemplateSection section) {
		Map<String, Object> out = new LinkedHashMap<>();
		out.put("section_id", section.getId());
		out.put("template_id", section.getTemplate().getId());
		out.put("title", section.getTitle());
		out.put("description", section.getDescription());
		out.put("order", section.getOrder());
		// These fields are in the API contract but not stored in the current phanmau table.
		out.put("is_required", "0");
		out.put("filled_by", "patient");
		out.put("questions", questionRepository.findBySection_IdOrderByOrderAscIdAsc(section.getId())
				.stream().map(this::questionView).toList());
		return out;
	}

	private Map<String, Object> questionView(TemplateQuestion question) {
		Map<String, Object> out = new LinkedHashMap<>();
		out.put("question_id", question.getCode());
		out.put("section_id", question.getSection().getId());
		out.put("question_text", question.getText());
		out.put("type_question", toApiType(question.getType()));
		out.put("is_required", Boolean.TRUE.equals(question.getRequired()) ? "1" : "0");
		out.put("order", question.getOrder());
		out.put("unit", question.getUnit());
		out.put("min_value", question.getMinimum());
		out.put("max_value", question.getMaximum());
		out.put("parent_question_id", question.getParentQuestionId() == null ? null :
				questionRepository.findById(question.getParentQuestionId()).map(TemplateQuestion::getCode).orElse(null));
		out.put("show_if_answer", question.getDisplayCondition() == null ? null : question.getDisplayCondition().toString());
		out.put("placeholder", null);
		out.put("help_text", null);
		out.put("allow_image", "0");
		out.put("trigger_image_upload", "0");
		out.put("options", optionRepository.findByQuestionIdOrderByOrderAscIdAsc(question.getId()).stream()
				.map(this::optionView).toList());
		return out;
	}

	private Map<String, Object> optionView(TemplateOption option) {
		return Map.of("id", option.getId(), "option_value", option.getCode().toLowerCase(Locale.ROOT),
				"option_text", option.getText(), "order", option.getOrder());
	}

	private void replaceOptions(TemplateQuestion question, List<Map<String, Object>> requested) {
		List<TemplateOption> current = optionRepository.findByQuestionIdOrderByOrderAscIdAsc(question.getId());
		Map<Long, TemplateOption> byId = new HashMap<>();
		current.forEach(option -> byId.put(option.getId(), option));
		Set<Long> retained = new HashSet<>();
		for (Map<String, Object> item : requested) {
			Object rawId = item.get("id");
			if (rawId == null) {
				TemplateOption option = new TemplateOption();
				option.setQuestionId(question.getId()); option.setQuestionType(question.getType());
				option.setCode(((String)item.get("option_value")).toUpperCase(Locale.ROOT));
				option.setText((String)item.get("option_text")); option.setOrder((Integer)item.get("order"));
				optionRepository.save(option);
			} else {
				Long id = positiveLong(rawId);
				TemplateOption option = byId.get(id);
				if (option == null) missing();
				option.setCode(((String)item.get("option_value")).toUpperCase(Locale.ROOT));
				option.setText((String)item.get("option_text")); option.setOrder((Integer)item.get("order"));
				retained.add(id);
			}
		}
		for (TemplateOption old : current) if (!retained.contains(old.getId())) optionRepository.delete(old);
		optionRepository.flush();
	}

	private MedicalFormTemplate requireTemplate(String code) {
		validateCode(code);
		return templateRepository.findFirstByCodeOrderByVersionDesc(code)
				.orElseThrow(() -> new ApiException(ResponseCode.OBJECT_NOT_EXISTED));
	}
	private TemplateSection requireSection(Long id) {
		if (id == null || id <= 0) invalid();
		return sectionRepository.findById(id).orElseThrow(() -> new ApiException(ResponseCode.OBJECT_NOT_EXISTED));
	}
	private TemplateQuestion requireQuestion(String code) {
		validateCode(code);
		return questionRepository.findByCode(code).orElseThrow(() -> new ApiException(ResponseCode.OBJECT_NOT_EXISTED));
	}
	private MedicalFormType resolveType(String requested) {
		if (requested != null) return typeRepository.findById(requested)
				.orElseThrow(() -> new ApiException(ResponseCode.PARAMETER_VALUE_INVALID));
		return typeRepository.findAll(Sort.by("code").ascending()).stream().findFirst()
				.orElseThrow(() -> new ApiException(ResponseCode.PARAMETER_VALUE_INVALID));
	}
	private Long resolveParent(Object raw, Long templateId) {
		if (raw == null) return null;
		if (!(raw instanceof String code)) throw new ApiException(ResponseCode.PARAMETER_TYPE_INVALID);
		return questionRepository.findByCodeAndTemplateId(code, templateId).map(TemplateQuestion::getId)
				.orElseThrow(() -> new ApiException(ResponseCode.OBJECT_NOT_EXISTED));
	}
	private Long inferParent(JsonNode condition, Long templateId) {
		if (!condition.fieldNames().hasNext()) return null;
		String code = condition.fieldNames().next();
		return questionRepository.findByCodeAndTemplateId(code, templateId).map(TemplateQuestion::getId).orElse(null);
	}

	private List<Map<String, Object>> parseOptions(Object raw) {
		if (raw == null) return List.of();
		if (!(raw instanceof List<?> list)) throw new ApiException(ResponseCode.PARAMETER_TYPE_INVALID);
		if (list.size() > 20) invalid();
		List<Map<String, Object>> parsed = new ArrayList<>();
		Set<String> values = new HashSet<>();
		int defaultOrder = 0;
		for (Object item : list) {
			if (!(item instanceof Map<?, ?>)) throw new ApiException(ResponseCode.PARAMETER_TYPE_INVALID);
			@SuppressWarnings("unchecked") Map<String, Object> option = (Map<String, Object>) item;
			String text = requiredText(option, "option_text", 200);
			String value = requiredText(option, "option_value", 50);
			if (!CODE.matcher(value.toUpperCase(Locale.ROOT)).matches() || !values.add(value.toLowerCase(Locale.ROOT))) invalid();
			Integer order = option.containsKey("order") ? requiredIntegerString(option, "order", 1, Integer.MAX_VALUE) : ++defaultOrder;
			Map<String, Object> output = new LinkedHashMap<>();
			output.put("id", option.get("id") == null ? null : positiveLong(option.get("id")));
			output.put("option_text", text); output.put("option_value", value); output.put("order", order);
			parsed.add(output);
		}
		return parsed;
	}
	private JsonNode parseCondition(Object raw) {
		if (raw == null) return null;
		if (!(raw instanceof String s)) throw new ApiException(ResponseCode.PARAMETER_TYPE_INVALID);
		try { JsonNode node = objectMapper.readTree(s); if (node == null || !node.isObject()) invalid(); return node; }
		catch (ApiException e) { throw e; } catch (Exception e) { invalid(); return null; }
	}
	private void validateOptionalQuestionFields(Map<String, Object> body) {
		for (String field : List.of("placeholder", "help_text")) if (body.containsKey(field)) optionalText(body, field, 500);
		for (String field : List.of("allow_image", "trigger_image_upload")) if (body.containsKey(field)) booleanString(body.get(field), field);
	}
	private void validateSectionFlags(Map<String, Object> body) {
		if (body.containsKey("is_required")) booleanString(body.get("is_required"), "is_required");
		if (body.containsKey("filled_by")) {
			Object value = body.get("filled_by");
			if (!(value instanceof String s)) throw new ApiException(ResponseCode.PARAMETER_TYPE_INVALID);
			if (!FILLED_BY.contains(s)) invalid();
		}
	}
	private BigDecimal optionalDecimal(Map<String, Object> body, String key) {
		Object value = body.get(key);
		if (value == null) return null;
		if (!(value instanceof String s)) throw new ApiException(ResponseCode.PARAMETER_TYPE_INVALID);
		try { return new BigDecimal(s); } catch (NumberFormatException e) { invalid(); return null; }
	}
	private String requiredText(Map<String, Object> body, String field, int max) {
		Object value = body == null ? null : body.get(field);
		if (value == null) missing();
		if (!(value instanceof String s)) throw new ApiException(ResponseCode.PARAMETER_TYPE_INVALID);
		if (s.isBlank() || s.length() > max || s.contains("<")) invalid();
		return s.trim();
	}
	private String optionalText(Map<String, Object> body, String field, int max) {
		Object value = body.get(field);
		if (value == null) return null;
		if (!(value instanceof String s)) throw new ApiException(ResponseCode.PARAMETER_TYPE_INVALID);
		if (s.length() > max) invalid();
		return s;
	}
	private int requiredIntegerString(Map<String, Object> body, String field, int min, int max) {
		Object value = body == null ? null : body.get(field);
		if (value == null) missing();
		if (!(value instanceof String s)) throw new ApiException(ResponseCode.PARAMETER_TYPE_INVALID);
		try { int number = Integer.parseInt(s); if (number < min || number > max) invalid(); return number; }
		catch (NumberFormatException e) { invalid(); return 0; }
	}
	private boolean booleanString(Object value, String field) {
		if (!(value instanceof String s)) throw new ApiException(ResponseCode.PARAMETER_TYPE_INVALID);
		if ("1".equals(s)) return true;
		if ("0".equals(s)) return false;
		invalid(); return false;
	}
	private void validateVersion(Object value) {
		if (value == null) return;
		if (!(value instanceof String s)) throw new ApiException(ResponseCode.PARAMETER_TYPE_INVALID);
		if (!s.matches("[1-9][0-9]*(\\.[0-9]+){0,2}")) invalid();
	}
	private void validateCode(String code) { if (code == null || !CODE.matcher(code).matches()) invalid(); }
	private String toDatabaseType(String api) { return switch (api) {
		case "text", "textarea" -> "CHU"; case "number" -> "SO"; case "date" -> "NGAY";
		case "radio", "select" -> "CHON_MOT"; case "checkbox" -> "CHON_NHIEU";
		default -> throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
	}; }
	private String toApiType(String db) { return switch (db) {
		case "SO" -> "number"; case "NGAY" -> "date"; case "CHON_MOT" -> "radio";
		case "CHON_NHIEU" -> "checkbox"; default -> "text";
	}; }
	private boolean isChoice(String type) { return Set.of("radio", "select", "checkbox").contains(type); }
	private Long positiveLong(Object raw) { try { long value = Long.parseLong(String.valueOf(raw)); if (value <= 0) invalid(); return value; } catch (RuntimeException e) { invalid(); return 0L; } }
	private void missing() { throw new ApiException(ResponseCode.PARAMETER_NOT_ENOUGH); }
	private void invalid() { throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID); }
}
