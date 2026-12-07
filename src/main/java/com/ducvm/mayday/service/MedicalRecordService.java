package com.ducvm.mayday.service;

import com.ducvm.mayday.dataset.medical_record.*;
import com.ducvm.mayday.entity.*;
import com.ducvm.mayday.exceptions.ApiException;
import com.ducvm.mayday.enums.ResponseCode;
import com.ducvm.mayday.repository.*;

import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class MedicalRecordService {

	private static final String ACUTE = "CAP";
	private static final String CHRONIC = "MAN";

	private static final String PENDING = "pending";
	private static final String IN_PROGRESS = "in_progress";
	private static final String COMPLETED = "completed";

	private final MedicalRecordRepository medicalRecordRepository;
	private final AcuteMedicalRecordRepository acuteMedicalRecordRepository;
	private final ChronicMedicalRecordRepository chronicMedicalRecordRepository;

	private final MedicalVisitRepository medicalVisitRepository;
	private final AcuteMedicalVisitRepository acuteMedicalVisitRepository;
	private final ChronicMedicalVisitRepository chronicMedicalVisitRepository;

	private final PatientRepository patientRepository;
	private final EmployeeRepository employeeRepository;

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

		Patient patient = patientRepository.findById(patientId)
				.orElseThrow(() ->
						new ApiException(ResponseCode.OBJECT_NOT_EXISTED));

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

			acuteMedicalRecordRepository.save(acuteRecord);
		} else {
			ChronicMedicalRecord chronicRecord = new ChronicMedicalRecord();
			chronicRecord.setId(medicalRecord.getId());

			chronicMedicalRecordRepository.save(chronicRecord);
		}

		return new MedicalRecordCreatedResponse(
				medicalRecord.getId(),
				patient.getId(),
				recordType,
				medicalRecord.getStatus()
		);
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
			records = medicalRecordRepository.findAll(pageable);
		} else {
			validateStatusFilter(status);
			records = medicalRecordRepository.findByStatus(status, pageable);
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
				record.getPreviouslyTreated()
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
				medicalRecordRepository.findByPatientIdOrderByIdDesc(patientId);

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
		visit.setVisitDate(LocalDate.now());
		visit.setVisitNumber(nextVisitNumber);

		medicalVisitRepository.save(visit);

		/*
		 * phienkham also has deferred subtype foreign keys.
		 * Insert the corresponding visit subtype in this transaction.
		 */
		if (ACUTE.equals(record.getRecordType())) {
			AcuteMedicalVisit acuteVisit = new AcuteMedicalVisit();
			acuteVisit.setMedicalVisitId(visit.getId());

			acuteMedicalVisitRepository.save(acuteVisit);
		} else {
			ChronicMedicalVisit chronicVisit = new ChronicMedicalVisit();
			chronicVisit.setMedicalVisitId(visit.getId());

			chronicMedicalVisitRepository.save(chronicVisit);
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

	public void finalizeMedicalRecord(
			Long medicalRecordId,
			Long doctorId,
			UpdateMedicalRecordStatusRequest request
	) {
		MedicalRecord record = findMedicalRecord(medicalRecordId);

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

		if (request.status() != null &&
				!COMPLETED.equals(request.status())) {
			throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
		}

		latestVisit.setInstructions(request.instructions());
		medicalVisitRepository.save(latestVisit);

		record.setStatus(COMPLETED);
		medicalRecordRepository.save(record);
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
	public void deleteMedicalRecord(Long medicalRecordId) {

		MedicalRecord medicalRecord = medicalRecordRepository
				.findById(medicalRecordId)
				.orElseThrow(() ->
						new EntityNotFoundException("Medical record not found")
				);

		medicalRecordRepository.delete(medicalRecord);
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