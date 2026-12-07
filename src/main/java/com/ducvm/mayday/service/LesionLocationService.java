package com.ducvm.mayday.service;

import com.ducvm.mayday.dataset.skin_lesion.LesionLocationCreateRequest;
import com.ducvm.mayday.dataset.skin_lesion.LesionLocationCreateResponse;
import com.ducvm.mayday.dataset.skin_lesion.LesionLocationListItem;
import com.ducvm.mayday.dataset.skin_lesion.LesionLocationUpdateRequest;
import com.ducvm.mayday.entity.LesionLocation;
import com.ducvm.mayday.entity.SkinLesionEpisode;
import com.ducvm.mayday.enums.ResponseCode;
import com.ducvm.mayday.exceptions.ApiException;
import com.ducvm.mayday.repository.LesionLocationRepository;
import com.ducvm.mayday.repository.SkinLesionEpisodeRepository;
import com.ducvm.mayday.repository.SkinLesionPhotoRepository;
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
public class LesionLocationService {

	private final LesionLocationRepository locationRepository;
	private final SkinLesionEpisodeRepository episodeRepository;
	private final SkinLesionPhotoRepository photoRepository;

	@Transactional
	public LesionLocationCreateResponse createLesionLocation(
			Long patientId,
			LesionLocationCreateRequest request
	) {
		SkinLesionEpisode episode = episodeRepository
				.findByIdAndPatient_Id(request.episodeId(), patientId)
				.orElseThrow(() ->
						new ApiException(ResponseCode.OBJECT_NOT_EXISTED)
				);

		LesionLocation location = new LesionLocation();
		location.setSkinLesionEpisode(episode);
		location.setBodyLocation(request.bodyLocation());
		location.setOnsetAt(request.occurredAt());
		location.setRelatedMedication(request.relatedMedication());
		location.setMedicationTimeBeforeOnset(
				request.medicationTimeBeforeOnset()
		);
		location.setOnsetContext(request.onsetContext());
		location.setOtherOnsetContext(request.otherOnsetContext());
		location.setTimeUnit(request.timeUnit());

		LesionLocation saved = locationRepository.save(location);

		return new LesionLocationCreateResponse(
				String.valueOf(saved.getId()),
				String.valueOf(episode.getId()),
				saved.getBodyLocation(),
				saved.getOnsetAt(),
				saved.getRelatedMedication(),
				saved.getMedicationTimeBeforeOnset(),
				saved.getOnsetContext(),
				saved.getOtherOnsetContext(),
				saved.getTimeUnit(),
				saved.getCreatedAt(),
				saved.getUpdatedAt()
		);
	}

	@Transactional(readOnly = true)
	public List<LesionLocationListItem> getLocationsByEpisode(
			Long patientId,
			Long episodeId
	) {
		SkinLesionEpisode episode = episodeRepository
				.findByIdAndPatient_Id(episodeId, patientId)
				.orElseThrow(() ->
						new ApiException(ResponseCode.OBJECT_NOT_EXISTED)
				);

		return locationRepository
				.findAllBySkinLesionEpisode_IdOrderByCreatedAtDesc(episode.getId())
				.stream()
				.map(location -> new LesionLocationListItem(
						String.valueOf(location.getId()),
						String.valueOf(episode.getId()),
						location.getBodyLocation(),
						location.getOnsetAt(),
						location.getOnsetContext(),
						location.getOtherOnsetContext(),
						location.getRelatedMedication(),
						location.getMedicationTimeBeforeOnset(),
						location.getTimeUnit(),
						location.getCreatedAt(),
						location.getUpdatedAt()
				))
				.toList();
	}

	@Transactional
	public LesionLocationCreateResponse updateLesionLocation(
			Long patientId,
			Long locationId,
			LesionLocationUpdateRequest request
	) {
		LesionLocation location = locationRepository
				.findByIdAndSkinLesionEpisode_Patient_Id(locationId, patientId)
				.orElseThrow(() ->
						new ApiException(ResponseCode.OBJECT_NOT_EXISTED)
				);

		location.setBodyLocation(request.bodyPart());

		if (request.occurredAt() != null) {
			location.setOnsetAt(parseOccurredAt(request.occurredAt()));
		}

		if (request.contextTags() != null) {
			location.setOnsetContext(request.contextTags());
		}

		if (request.contextOther() != null) {
			location.setOtherOnsetContext(request.contextOther());
		}

		if (request.medicationName() != null) {
			location.setRelatedMedication(request.medicationName());
		}

		if (request.medicationTakenAt() != null) {
			location.setMedicationTimeBeforeOnset(
					request.medicationTakenAt()
			);
		}

		if (request.medicationUnit() != null) {
			location.setTimeUnit(request.medicationUnit());
		}

		LesionLocation saved = locationRepository.save(location);

		return new LesionLocationCreateResponse(
				String.valueOf(saved.getId()),
				String.valueOf(saved.getSkinLesionEpisode().getId()),
				saved.getBodyLocation(),
				saved.getOnsetAt(),
				saved.getRelatedMedication(),
				saved.getMedicationTimeBeforeOnset(),
				saved.getOnsetContext(),
				saved.getOtherOnsetContext(),
				saved.getTimeUnit(),
				saved.getCreatedAt(),
				saved.getUpdatedAt()
		);
	}

	@Transactional
	public void deleteLesionLocation(Long patientId, Long locationId) {
		LesionLocation location = locationRepository
				.findByIdAndSkinLesionEpisode_Patient_Id(locationId, patientId)
				.orElseThrow(() ->
						new ApiException(ResponseCode.OBJECT_NOT_EXISTED)
				);

		photoRepository.detachPhotosFromLocation(locationId);

		locationRepository.delete(location);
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
