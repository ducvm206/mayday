package com.ducvm.mayday.service;

import com.ducvm.mayday.dataset.*;
import com.ducvm.mayday.dataset.skin_lesion.*;
import com.ducvm.mayday.entity.ChronicMedicalRecord;
import com.ducvm.mayday.entity.Patient;
import com.ducvm.mayday.entity.SkinLesionEpisode;
import com.ducvm.mayday.enums.ResponseCode;
import com.ducvm.mayday.exceptions.ApiException;
import com.ducvm.mayday.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SkinLesionEpisodeService {

	private final SkinLesionEpisodeRepository episodeRepository;
	private final ChronicMedicalRecordRepository chronicMedicalRecordRepository;
	private final PatientRepository patientRepository;
	private final MedicalRecordRepository medicalRecordRepository;
	private final SkinLesionPhotoRepository photoRepository;
	private final LesionLocationRepository locationRepository;

	// lesion01: GET /api/v1/lesion-episodes/my
	@Transactional(readOnly = true)
	public List<SkinLesionEpisodeListItem> getMyLesionEpisodes(
			Long patientId,
			Long medicalRecordId
	) {
		List<SkinLesionEpisode> episodes;

		if (medicalRecordId == null) {
			episodes = episodeRepository
					.findAllByPatient_IdOrderByCreatedAtDesc(patientId);
		} else {
			episodes = episodeRepository
					.findAllByPatient_IdAndChronicMedicalRecord_IdOrderByCreatedAtDesc(
							patientId,
							medicalRecordId
					);
		}

		return episodes.stream()
				.map(this::toListItem)
				.toList();
	}

	// lesion02: POST /api/v1/lesion-episodes
	@Transactional
	public SkinLesionEpisodeCreateResponse createLesionEpisode(
			Long patientId,
			SkinLesionEpisodeCreateRequest request
	) {
		Patient patient = patientRepository.findById(patientId)
				.orElseThrow(() ->
						new IllegalArgumentException("Patient not found")
				);

		Long medicalRecordId = Long.valueOf(request.medicalRecordId());

		ChronicMedicalRecord medicalRecord =
				chronicMedicalRecordRepository
						.findByIdAndPatient_Id(medicalRecordId, patientId)
						.orElseThrow(() ->
								new IllegalArgumentException("Medical record not found")
						);

		SkinLesionEpisode episode = new SkinLesionEpisode();

		episode.setPatient(patient);
		episode.setChronicMedicalRecord(medicalRecord);
		episode.setEpisodeName(request.name());
		episode.setOnsetAt(parseOccurredAt(request.occurredAt()));
		episode.setOnsetContext(request.contextTags());
		episode.setOtherOnsetContext(request.contextOther());
		episode.setMedicationNearOnset(request.medicationName());
		episode.setMedicationTimeBeforeOnset(request.medicationTakenAgo());
		episode.setTimeUnit(request.medicationUnit());
		episode.setEpisodeDetails(request.description());

		SkinLesionEpisode saved = episodeRepository.save(episode);

		return toCreateResponse(saved);
	}

	@Transactional
	public SkinLesionEpisodeCreateResponse updateLesionEpisode(
			Long patientId,
			Long episodeId,
			SkinLesionEpisodeUpdateRequest request
	) {
		SkinLesionEpisode episode = episodeRepository
				.findByIdAndPatient_Id(episodeId, patientId)
				.orElseThrow(() ->
						new ApiException(ResponseCode.OBJECT_NOT_EXISTED)
				);

		ChronicMedicalRecord chronicRecord = episode.getChronicMedicalRecord();

		if (chronicRecord != null
				&& medicalRecordRepository
				.findByIdAndStatus(chronicRecord.getId(), "completed")
				.isPresent()) {
			throw new ApiException(ResponseCode.ACTION_ALREADY_DONE);
		}

		if (request.name() != null) {
			episode.setEpisodeName(request.name());
		}

		if (request.occurredAt() != null) {
			episode.setOnsetAt(parseOccurredAt(request.occurredAt()));
		}

		if (request.contextTags() != null) {
			episode.setOnsetContext(request.contextTags());
		}

		if (request.contextOther() != null) {
			episode.setOtherOnsetContext(request.contextOther());
		}

		if (request.description() != null) {
			episode.setEpisodeDetails(request.description());
		}

		if (request.medicationName() != null) {
			episode.setMedicationNearOnset(request.medicationName());
		}

		if (request.medicationTakenAgo() != null) {
			episode.setMedicationTimeBeforeOnset(
					request.medicationTakenAgo()
			);
		}

		if (request.medicationUnit() != null) {
			episode.setTimeUnit(request.medicationUnit());
		}

		SkinLesionEpisode saved = episodeRepository.save(episode);

		return toCreateResponse(saved);
	}

	@Transactional
	public void deleteLesionEpisode(Long patientId, Long episodeId) {
		SkinLesionEpisode episode = episodeRepository
				.findByIdAndPatient_Id(episodeId, patientId)
				.orElseThrow(() ->
						new ApiException(ResponseCode.OBJECT_NOT_EXISTED)
				);

		photoRepository.deleteAllBySkinLesionEpisode_Id(episodeId);

		locationRepository.deleteAllBySkinLesionEpisode_Id(episodeId);

		episodeRepository.delete(episode);
	}

	@Transactional(readOnly = true)
	public SkinLesionEpisodeDetailResponse getLesionEpisode(
			Long patientId,
			Long episodeId
	) {
		SkinLesionEpisode episode = episodeRepository
				.findByIdAndPatient_Id(episodeId, patientId)
				.orElseThrow(() ->
						new ApiException(ResponseCode.OBJECT_NOT_EXISTED)
				);

		return new SkinLesionEpisodeDetailResponse(
				String.valueOf(episode.getId()),
				episode.getChronicMedicalRecord() == null
						? null
						: String.valueOf(episode.getChronicMedicalRecord().getId()),
				String.valueOf(episode.getPatient().getId()),
				episode.getEpisodeName(),
				episode.getOnsetAt(),
				episode.getOnsetContext(),
				episode.getOtherOnsetContext(),
				episode.getMedicationNearOnset(),
				episode.getMedicationTimeBeforeOnset(),
				episode.getTimeUnit(),
				episode.getEpisodeDetails(),
				episode.getCreatedAt(),
				episode.getUpdatedAt()
		);
	}

	// lesion01 response mapping
	private SkinLesionEpisodeListItem toListItem(
			SkinLesionEpisode episode
	) {
		return new SkinLesionEpisodeListItem(
				episode.getId().toString(),
				episode.getChronicMedicalRecord() == null
						? null
						: episode.getChronicMedicalRecord().getId().toString(),
				episode.getPatient().getId().toString(),
				episode.getEpisodeName(),
				episode.getOnsetAt(),
				episode.getEpisodeDetails(),
				episode.getCreatedAt(),
				episode.getUpdatedAt()
		);
	}

	// lesion02 response mapping
	private SkinLesionEpisodeCreateResponse toCreateResponse(
			SkinLesionEpisode episode
	) {
		return new SkinLesionEpisodeCreateResponse(
				episode.getId().toString(),
				episode.getChronicMedicalRecord().getId().toString(),
				episode.getPatient().getId().toString(),
				episode.getEpisodeName(),
				episode.getOnsetAt(),
				episode.getOnsetContext(),
				episode.getOtherOnsetContext(),
				episode.getMedicationNearOnset(),
				episode.getMedicationTimeBeforeOnset(),
				episode.getTimeUnit(),
				episode.getEpisodeDetails(),
				episode.getCreatedAt(),
				episode.getUpdatedAt()
		);
	}

	private Instant parseOccurredAt(String occurredAt) {
		if (occurredAt == null || occurredAt.isBlank()) {
			return null;
		}

		return LocalDateTime.parse(
				occurredAt,
				DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
		).atZone(ZoneId.of("Asia/Ho_Chi_Minh")).toInstant();
	}
}
