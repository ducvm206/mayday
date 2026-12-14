package com.ducvm.mayday.service;

import com.ducvm.mayday.dataset.medical_record.*;
import com.ducvm.mayday.entity.*;
import com.ducvm.mayday.exception.ApiException;
import com.ducvm.mayday.enums.ResponseCode;
import com.ducvm.mayday.repository.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import jakarta.persistence.EntityManager;

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;

@Service
@RequiredArgsConstructor
@Transactional
public class MedicalRecordService {

	private static final String ACUTE = "CAP";
	private static final String CHRONIC = "MAN";

	private static final String PENDING = "pending";
	private static final String IN_PROGRESS = "in_progress";
	private static final String COMPLETED = "completed";
	private static final String CANCELLED = "cancelled";

	private final MedicalRecordRepository medicalRecordRepository;
	private final AcuteMedicalRecordRepository acuteMedicalRecordRepository;
	private final ChronicMedicalRecordRepository chronicMedicalRecordRepository;

	private final MedicalVisitRepository medicalVisitRepository;
	private final AcuteMedicalVisitRepository acuteMedicalVisitRepository;
	private final ChronicMedicalVisitRepository chronicMedicalVisitRepository;

	private final PatientRepository patientRepository;
	private final EmployeeRepository employeeRepository;
	private final MedicalFormTemplateRepository templateRepository;
	private final MedicalFormSubmissionRepository submissionRepository;
	private final TemplateQuestionRepository questionRepository;
	private final TemplateOptionRepository optionRepository;
	private final EntityManager entityManager;
	private final ObjectMapper objectMapper;
	private final Clock clock;

	// =========================================================
	// medrec03 - Create medical record
	// =========================================================

	public MedicalRecordCreatedResponse createMedicalRecord(
			Long patientId,
			String recordType
	) {
		if (patientId == null) {
			throw new ApiException(ResponseCode.PARAMETER_NOT_ENOUGH);
		}

		validateRecordType(recordType);

		return createMedicalRecord(patientId, null, recordType, null, null);
	}

	public MedicalRecordCreatedResponse createMedicalRecord(
			Long patientId, String templateIdentifier, String requestedRecordType,
			List<CreateMedicalRecordRequest.Answer> answers, Long createdByPersonId
	) {
		if (patientId == null) throw new ApiException(ResponseCode.PARAMETER_NOT_ENOUGH);
		Patient patient = patientRepository.findById(patientId).orElseThrow(() -> new ApiException(ResponseCode.OBJECT_NOT_EXISTED));
		MedicalFormTemplate template = null;
		if (templateIdentifier != null && !templateIdentifier.isBlank()) {
			template = resolveTemplate(templateIdentifier);
			if (!"DANG_DUNG".equals(template.getStatus())) throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
		}
		String recordType = requestedRecordType;
		if (recordType == null && template != null) recordType = inferRecordType(template);
		validateRecordType(recordType);
		if (answers != null && template == null) throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);

		MedicalRecord medicalRecord = new MedicalRecord();

		medicalRecord.setPatientId(patient.getId());
		medicalRecord.setRecordType(recordType);
		medicalRecord.setStatus(PENDING);

		medicalRecord = medicalRecordRepository.save(medicalRecord);

		/*
		 * The parent table has deferred foreign keys to the subtype
		 * tables. Insert the corresponding subtype in the same
		 * transaction.
		 */
		if (ACUTE.equals(recordType)) {
			AcuteMedicalRecord acuteRecord = new AcuteMedicalRecord();
			acuteRecord.setId(medicalRecord.getId());
			acuteRecord.setUpdatedAt(Instant.now(clock));

			acuteMedicalRecordRepository.save(acuteRecord);
		} else {
			ChronicMedicalRecord chronicRecord = new ChronicMedicalRecord();
			chronicRecord.setId(medicalRecord.getId());

			chronicMedicalRecordRepository.save(chronicRecord);
		}

		Instant createdAt = null;
		if (template != null) {
			MedicalFormSubmission submission = new MedicalFormSubmission();
			submission.setTemplateId(template.getId());
			submission.setTemplateType(template.getTemplateType().getCode());
			submission.setPatientId(patient.getId());
			submission.setMedicalRecordId(medicalRecord.getId());
			submission.setAnsweredByPersonId(createdByPersonId);
			submission.setStatus("DANG_TRA_LOI");
			submission = submissionRepository.saveAndFlush(submission);
			createdAt = submission.getCreatedAt();
			if (answers != null && !answers.isEmpty()) saveAnswers(template, submission, answers);
		}

		return new MedicalRecordCreatedResponse(
				medicalRecord.getId(),
				patient.getId(),
				recordType,
				medicalRecord.getStatus(),
				template == null ? null : template.getCode(),
				createdByPersonId,
				null,
				null,
				createdAt
		);
	}

	private MedicalFormTemplate resolveTemplate(String identifier) {
		try {
			return templateRepository.findById(Long.valueOf(identifier)).orElseThrow(() -> new ApiException(ResponseCode.OBJECT_NOT_EXISTED));
		} catch (NumberFormatException ignored) {
			return templateRepository.findFirstByCodeOrderByVersionDesc(identifier).orElseThrow(() -> new ApiException(ResponseCode.OBJECT_NOT_EXISTED));
		}
	}

	private String inferRecordType(MedicalFormTemplate template) {
		String identity = (template.getCode() + " " + template.getTemplateType().getCode()).toUpperCase();
		if (identity.matches(".*(^|[^A-Z])CAP([^A-Z]|$).*")) return ACUTE;
		if (identity.matches(".*(^|[^A-Z])MAN([^A-Z]|$).*")) return CHRONIC;
		throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
	}

	private void saveAnswers(MedicalFormTemplate template, MedicalFormSubmission submission,
			List<CreateMedicalRecordRequest.Answer> answers) {
		if (answers.size() > 200) throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
		Map<String, com.fasterxml.jackson.databind.JsonNode> values = new LinkedHashMap<>();
		for (CreateMedicalRecordRequest.Answer answer : answers) {
			if (answer == null || answer.questionId() == null) throw new ApiException(ResponseCode.PARAMETER_NOT_ENOUGH);
			TemplateQuestion question = questionRepository.findById(answer.questionId())
					.filter(q -> template.getId().equals(q.getTemplateId()))
					.orElseThrow(() -> new ApiException(ResponseCode.OBJECT_NOT_EXISTED));
			if (values.containsKey(question.getCode())) throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
			com.fasterxml.jackson.databind.JsonNode value = answer.answerValue();
			if (answer.questionOptionId() != null) {
				TemplateOption option = optionRepository.findById(answer.questionOptionId())
						.filter(o -> o.getQuestionId().equals(question.getId()))
						.orElseThrow(() -> new ApiException(ResponseCode.OBJECT_NOT_EXISTED));
				if ("CHON_NHIEU".equals(question.getType())) {
					ArrayNode array = objectMapper.createArrayNode(); array.add(option.getCode()); value = array;
				} else value = objectMapper.getNodeFactory().textNode(option.getCode());
			} else if (value == null && answer.answerText() != null) {
				value = objectMapper.getNodeFactory().textNode(answer.answerText());
			}
			if (value == null || value.isNull()) throw new ApiException(ResponseCode.PARAMETER_NOT_ENOUGH);
			values.put(question.getCode(), value);
		}
		try {
			String json = objectMapper.writeValueAsString(values);
			entityManager.createNativeQuery("select public.fn_luu_cau_tra_loi(:formId, cast(:answers as jsonb))")
					.setParameter("formId", submission.getId()).setParameter("answers", json).getSingleResult();
		} catch (ApiException ex) { throw ex; }
		catch (Exception ex) { throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID); }
	}

	// =========================================================
	// medrec04 - Get all medical records
	// =========================================================

	@Transactional(readOnly = true)
	public Page<MedicalRecordListItem> getAllMedicalRecords(
			String status,
			Pageable pageable
	) {
		Page<MedicalRecord> records;

		if (status == null || status.isBlank()) {
			records = medicalRecordRepository.findAllByStatusNot(CANCELLED, pageable);
		} else {
			validateStatusFilter(status);
			records = medicalRecordRepository.findByStatusAndStatusNot(
					status, CANCELLED, pageable);
		}

		return records.map(this::toListItem);
	}

	private MedicalRecordListItem toListItem(MedicalRecord record) {
		return new MedicalRecordListItem(
				record.getId(),
				record.getPatientId(),
				record.getRecordType(),
				record.getStatus(),
				record.getFirstVisitTime()
		);
	}

	// =========================================================
	// medrec05 - Get medical record details
	// =========================================================

	@Transactional(readOnly = true)
	public MedicalRecordResponse getMedicalRecord(Long medicalRecordId) {
		MedicalRecord record = findMedicalRecord(medicalRecordId);
		MedicalVisit latestVisit = medicalVisitRepository.findTopByMedicalRecord_IdOrderByVisitNumberDesc(record.getId()).orElse(null);
		MedicalFormSubmission form = submissionRepository.findFirstByMedicalRecordIdOrderByIdDesc(record.getId()).orElse(null);

		return new MedicalRecordResponse(
				record.getId(),
				record.getPatientId(),
				record.getRecordType(),
				record.getFirstVisitTime(),
				record.getOutpatientTreatmentStartDate(),
				record.getOutpatientTreatmentEndDate(),
				record.getReferralDiagnosis(),
				record.getInitialClinicDiagnosis(),
				record.getInsuranceTreatmentOutcome(),
				record.getOnsetDurationWeeks(),
				record.getStatus(),
				record.getFamilyHistoryStatus(),
				record.getFamilyHistoryDetails(),
				record.getPreviouslyTreated(),
				record.getCancelledByPersonId(),
				record.getCancelledAt(),
				record.getCancellationReason(),
				form == null || form.getTemplate() == null ? null : form.getTemplate().getCode(),
				form == null ? null : form.getAnsweredByPersonId(),
				latestVisit == null || latestVisit.getDoctor() == null ? null : latestVisit.getDoctor().getId(),
				latestVisit == null ? null : latestVisit.getInstructions(),
				form == null ? null : form.getCreatedAt(),
				form == null ? null : form.getSubmittedAt()
		);
	}

	// =========================================================
	// medrec06 - Get medical record summary
	// =========================================================

	@Transactional(readOnly = true)
	public MedicalRecordSummaryResponse getMedicalRecordSummary(
			Long medicalRecordId
	) {
		MedicalRecord record = findMedicalRecord(medicalRecordId);

		Patient patient = patientRepository.findById(record.getPatientId())
				.orElseThrow(() ->
						new ApiException(ResponseCode.OBJECT_NOT_EXISTED));

		return new MedicalRecordSummaryResponse(
				record.getId(),
				record.getStatus(),
				patient.getFullName(),
				record.getFirstVisitTime()
		);
	}

	// =========================================================
	// medrec13 - Get patient's medical record history
	// =========================================================

	@Transactional(readOnly = true)
	public List<MedicalRecordHistoryItemResponse> getPatientMedicalRecordHistory(
			Long patientId
	) {
		if (!patientRepository.existsById(patientId)) {
			throw new ApiException(ResponseCode.OBJECT_NOT_EXISTED);
		}

		List<MedicalRecord> records =
				medicalRecordRepository.findByPatientIdAndStatusNotOrderByIdDesc(
						patientId, CANCELLED);

		return records.stream()
				.map(record -> {
					MedicalVisit latestVisit =
							medicalVisitRepository
									.findTopByMedicalRecord_IdOrderByVisitNumberDesc(
											record.getId()
									)
									.orElse(null);

					String instructions = latestVisit == null
							? null
							: latestVisit.getInstructions();

					return new MedicalRecordHistoryItemResponse(
							record.getId(),
							record.getStatus(),
							instructions,
							record.getFirstVisitTime()
					);
				})
				.toList();
	}

	// =========================================================
	// medrec07 - Accept medical record
	// =========================================================

	public AcceptMedicalRecordResponse acceptMedicalRecord(
			Long medicalRecordId,
			Long doctorId
	) {
		/*
		 * Lock the record to prevent two doctors from accepting
		 * the same pending record concurrently.
		 */
		MedicalRecord record = medicalRecordRepository
				.findByIdForUpdate(medicalRecordId)
				.orElseThrow(() ->
						new ApiException(ResponseCode.OBJECT_NOT_EXISTED));

		if (IN_PROGRESS.equals(record.getStatus())) {
			throw new ApiException(ResponseCode.ACTION_ALREADY_DONE);
		}

		if (!PENDING.equals(record.getStatus())) {
			throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
		}

		Employee doctor = employeeRepository.findById(doctorId)
				.orElseThrow(() ->
						new ApiException(ResponseCode.OBJECT_NOT_EXISTED));

		Integer nextVisitNumber = medicalVisitRepository
				.findTopByMedicalRecord_IdOrderByVisitNumberDesc(record.getId())
				.map(visit -> visit.getVisitNumber() + 1)
				.orElse(1);

		MedicalVisit visit = new MedicalVisit();

		visit.setMedicalRecord(record);
		visit.setDoctor(doctor);
		visit.setVisitDate(LocalDate.now(clock));
		visit.setVisitNumber(nextVisitNumber);

		// JOINED inheritance persists the shared visit row and its subtype
		// together. Saving a blank base visit first would create a second row.
		if (ACUTE.equals(record.getRecordType())) {
			AcuteMedicalVisit acuteVisit = new AcuteMedicalVisit();
			copyVisitFields(visit, acuteVisit);
			acuteMedicalVisitRepository.save(acuteVisit);
		} else {
			ChronicMedicalVisit chronicVisit = new ChronicMedicalVisit();
			copyVisitFields(visit, chronicVisit);
			chronicMedicalVisitRepository.save(chronicVisit);
		}

		if (record.getFirstVisitTime() == null) {
			record.setFirstVisitTime(Instant.now(clock));
		}
		record.setStatus(IN_PROGRESS);
		medicalRecordRepository.save(record);

		return new AcceptMedicalRecordResponse(
				record.getId(),
				doctor.getId(),
				record.getStatus()
		);
	}

	// =========================================================
	// medrec11 - Finalize medical record
	// =========================================================

	public MedicalRecordResponse finalizeMedicalRecord(
			Long medicalRecordId,
			Long doctorId,
			UpdateMedicalRecordStatusRequest request
	) {
		MedicalRecord record = medicalRecordRepository
				.findByIdForUpdate(medicalRecordId)
				.orElseThrow(() -> new ApiException(ResponseCode.OBJECT_NOT_EXISTED));

		if (!IN_PROGRESS.equals(record.getStatus())) {
			throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
		}

		MedicalVisit latestVisit = medicalVisitRepository
				.findTopByMedicalRecord_IdOrderByVisitNumberDesc(record.getId())
				.orElseThrow(() ->
						new ApiException(ResponseCode.OBJECT_NOT_EXISTED));

		/*
		 * Only the doctor assigned to the current visit can finalize
		 * this medical record.
		 */
		if (!latestVisit.getDoctor().getId().equals(doctorId)) {
			throw new ApiException(ResponseCode.NOT_ACCESS);
		}

		if (request == null || (!COMPLETED.equals(request.status())
				&& !CANCELLED.equals(request.status()))) {
			throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
		}

		latestVisit.setInstructions(request.instructions());
		medicalVisitRepository.save(latestVisit);

		record.setStatus(request.status());
		medicalRecordRepository.save(record);
		if (COMPLETED.equals(request.status())) {
			MedicalFormSubmission form = submissionRepository.findFirstByMedicalRecordIdOrderByIdDesc(record.getId()).orElse(null);
			if (form != null && "DANG_TRA_LOI".equals(form.getStatus())) {
				entityManager.createNativeQuery("select public.fn_nop_phieu(:formId)").setParameter("formId", form.getId()).getSingleResult();
			}
		}
		return getMedicalRecord(record.getId());
	}

	public List<MedicalRecordClassificationQuestionResponse> getClassificationQuestions() {

		return List.of(
				new MedicalRecordClassificationQuestionResponse(
						"PREVIOUSLY_EXAMINED",
						"Has the patient been examined before?",
						"BOOLEAN",
						List.of("YES", "NO")
				),

				new MedicalRecordClassificationQuestionResponse(
						"HAS_CHRONIC_DISEASE",
						"Does the patient have a chronic disease?",
						"BOOLEAN",
						List.of("YES", "NO")
				)
		);
	}

	@Transactional
	public void cancelMedicalRecord(Long medicalRecordId, Long accountId, String reason) {
		if (accountId == null || reason == null || reason.isBlank()) {
			throw new ApiException(ResponseCode.PARAMETER_NOT_ENOUGH);
		}

		MedicalRecord medicalRecord = medicalRecordRepository
				.findByIdForUpdate(medicalRecordId)
				.orElseThrow(() ->
						new ApiException(ResponseCode.OBJECT_NOT_EXISTED)
				);

		if (CANCELLED.equals(medicalRecord.getStatus())) {
			throw new ApiException(ResponseCode.ACTION_ALREADY_DONE);
		}

		entityManager.createNativeQuery("select public.fn_huy_ho_so(:recordId, :personId, :reason)")
				.setParameter("recordId", medicalRecordId)
				.setParameter("personId", accountId)
				.setParameter("reason", reason.trim()).getSingleResult();
	}

	private void copyVisitFields(MedicalVisit source, MedicalVisit target) {
		target.setMedicalRecord(source.getMedicalRecord());
		target.setDoctor(source.getDoctor());
		target.setVisitDate(source.getVisitDate());
		target.setVisitNumber(source.getVisitNumber());
	}

	// =========================================================
	// Helpers
	// =========================================================

	private MedicalRecord findMedicalRecord(Long medicalRecordId) {
		return medicalRecordRepository.findById(medicalRecordId)
				.orElseThrow(() ->
						new ApiException(ResponseCode.OBJECT_NOT_EXISTED));
	}

	private void validateRecordType(String recordType) {
		if (!ACUTE.equals(recordType) && !CHRONIC.equals(recordType)) {
			throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
		}
	}

	private void validateStatusFilter(String status) {
		if (!PENDING.equals(status)
				&& !IN_PROGRESS.equals(status)
				&& !COMPLETED.equals(status)) {
			throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
		}
	}
}
