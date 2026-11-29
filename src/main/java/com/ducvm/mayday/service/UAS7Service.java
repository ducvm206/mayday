package com.ducvm.mayday.service;

import com.ducvm.mayday.dataset.CreateUAS7ScoreRequest;
import com.ducvm.mayday.dataset.UAS7EligibilityResponse;
import com.ducvm.mayday.dataset.UAS7ScoreResponse;
import com.ducvm.mayday.entity.DailyUASLog;
import com.ducvm.mayday.entity.MedicalRecord;
import com.ducvm.mayday.entity.Patient;
import com.ducvm.mayday.exceptions.ApiException;
import com.ducvm.mayday.enums.ResponseCode;
import com.ducvm.mayday.repository.DailyUASLogRepository;
import com.ducvm.mayday.repository.MedicalRecordRepository;
import com.ducvm.mayday.repository.PatientRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class UAS7Service {

	private static final String CHRONIC_RECORD_TYPE = "MAN";
	private static final String ACTIVE_RECORD_STATUS = "in_progress";

	private final DailyUASLogRepository dailyUASLogRepository;
	private final PatientRepository patientRepository;
	private final MedicalRecordRepository medicalRecordRepository;

	/**
	 * UAS701
	 * Checks whether the patient has an active chronic medical record.
	 */
	@Transactional(readOnly = true)
	public UAS7EligibilityResponse checkEligibility(Long patientId) {

		Patient patient = patientRepository.findById(patientId)
				.orElseThrow(() ->
						new ApiException(ResponseCode.OBJECT_NOT_EXISTED));

		MedicalRecord medicalRecord = medicalRecordRepository
				.findFirstByPatientIdAndRecordTypeAndStatusOrderByIdDesc(
						patient.getId(),
						CHRONIC_RECORD_TYPE,
						ACTIVE_RECORD_STATUS
				)
				.orElse(null);

		if (medicalRecord == null) {
			return new UAS7EligibilityResponse("false", null);
		}

		return new UAS7EligibilityResponse(
				"true",
				String.valueOf(medicalRecord.getId())
		);
	}

	/**
	 * UAS702
	 * Creates a daily UAS7 score for the authenticated patient.
	 */
	@Transactional
	public UAS7ScoreResponse createScore(
			Long patientId,
			CreateUAS7ScoreRequest request
	) {

		if (request.scoreDate() == null) {
			throw new ApiException(ResponseCode.PARAMETER_NOT_ENOUGH);
		}

		Short iss7 = parseScore(request.iss7());
		Short hss7 = parseScore(request.hss7());

		if (iss7 < 0 || iss7 > 3 || hss7 < 0 || hss7 > 3) {
			throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
		}

		Patient patient = patientRepository.findById(patientId)
				.orElseThrow(() ->
						new ApiException(ResponseCode.OBJECT_NOT_EXISTED));

		if (dailyUASLogRepository.existsByPatient_IdAndScoringDate(
				patientId,
				request.scoreDate()
		)) {
			throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
		}

		DailyUASLog log = new DailyUASLog();
		log.setPatient(patient);
		log.setScoringDate(request.scoreDate());
		log.setItchScore(iss7);
		log.setWhealScore(hss7);

		try {
			DailyUASLog saved = dailyUASLogRepository.saveAndFlush(log);
			return toResponse(saved);

		} catch (DataIntegrityViolationException e) {
			// Also handles concurrent submissions for the same patient/date.
			throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
		}
	}

	/**
	 * UAS704
	 * Retrieves all daily UAS7 scores belonging to a patient.
	 */
	@Transactional(readOnly = true)
	public List<UAS7ScoreResponse> getPatientScoreHistory(Long patientId) {

		patientRepository.findById(patientId)
				.orElseThrow(() ->
						new ApiException(ResponseCode.OBJECT_NOT_EXISTED));

		return dailyUASLogRepository
				.findByPatient_IdOrderByScoringDateDesc(patientId)
				.stream()
				.map(this::toResponse)
				.toList();
	}

	private Short parseScore(String value) {

		if (value == null || value.isBlank()) {
			throw new ApiException(ResponseCode.PARAMETER_NOT_ENOUGH);
		}

		try {
			return Short.parseShort(value.trim());
		} catch (NumberFormatException e) {
			throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
		}
	}

	private UAS7ScoreResponse toResponse(DailyUASLog log) {

		return new UAS7ScoreResponse(
				log.getId(),
				log.getPatient().getId(),
				log.getScoringDate(),
				log.getItchScore(),
				log.getWhealScore(),
				log.getDailyUasScore()
		);
	}
}
