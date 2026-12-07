package com.ducvm.mayday.service;

import com.ducvm.mayday.dataset.AttachmentInfoResponse;
import com.ducvm.mayday.dataset.skin_lesion.SkinLesionPhotoCreateRequest;
import com.ducvm.mayday.dataset.skin_lesion.SkinLesionPhotoCreateResponse;
import com.ducvm.mayday.dataset.skin_lesion.SkinLesionPhotoListItem;
import com.ducvm.mayday.dataset.skin_lesion.SkinLesionPhotoUpdateRequest;
import com.ducvm.mayday.entity.Attachment;
import com.ducvm.mayday.entity.LesionLocation;
import com.ducvm.mayday.entity.SkinLesionEpisode;
import com.ducvm.mayday.entity.SkinLesionPhoto;
import com.ducvm.mayday.enums.ResponseCode;
import com.ducvm.mayday.exceptions.ApiException;
import com.ducvm.mayday.repository.AttachmentRepository;
import com.ducvm.mayday.repository.LesionLocationRepository;
import com.ducvm.mayday.repository.SkinLesionEpisodeRepository;
import com.ducvm.mayday.repository.SkinLesionPhotoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

import static java.util.stream.Collectors.toList;

@Service
@RequiredArgsConstructor
public class LesionPhotoService {

	private final SkinLesionPhotoRepository photoRepository;
	private final SkinLesionEpisodeRepository episodeRepository;
	private final LesionLocationRepository locationRepository;
	private final AttachmentRepository attachmentRepository;

	@Transactional
	public SkinLesionPhotoCreateResponse createLesionPhoto(
			Long patientId,
			SkinLesionPhotoCreateRequest request
	) {
		SkinLesionEpisode episode = episodeRepository
				.findByIdAndPatient_Id(request.episodeId(), patientId)
				.orElseThrow(() ->
						new ApiException(ResponseCode.OBJECT_NOT_EXISTED)
				);

		Attachment attachment = attachmentRepository
				.findById(request.attachmentId())
				.orElseThrow(() ->
						new ApiException(ResponseCode.OBJECT_NOT_EXISTED)
				);

		LesionLocation location = null;

		if (request.locationId() != null) {
			location = locationRepository
					.findByIdAndSkinLesionEpisode_IdAndSkinLesionEpisode_Patient_Id(
							request.locationId(),
							episode.getId(),
							patientId
					)
					.orElseThrow(() ->
							new ApiException(ResponseCode.OBJECT_NOT_EXISTED)
					);
		}

		SkinLesionPhoto photo = new SkinLesionPhoto();

		photo.setAttachment(attachment);
		photo.setSkinLesionEpisode(episode);
		photo.setLesionLocation(location);
		photo.setCapturedAt(request.takenAt());
		photo.setProgressionStage(request.milestone());
		photo.setItchScore(request.itchScore());
		photo.setPainScore(request.painScore());
		photo.setBurningScore(request.burnScore());
		photo.setWhealCount(request.hivesCount());
		photo.setLocalAuasScore(request.localAuas());
		photo.setImageUrl(request.annotatedUrl());

		SkinLesionPhoto saved = photoRepository.save(photo);

		return new SkinLesionPhotoCreateResponse(
				String.valueOf(saved.getId()),
				String.valueOf(episode.getId()),
				location == null ? null : String.valueOf(location.getId()),
				String.valueOf(attachment.getId()),
				saved.getCapturedAt(),
				saved.getProgressionStage(),
				saved.getItchScore(),
				saved.getPainScore(),
				saved.getBurningScore(),
				saved.getWhealCount(),
				saved.getLocalAuasScore(),
				saved.getImageUrl(),
				saved.getCreatedAt(),
				saved.getUpdatedAt()
		);
	}

	@Transactional(readOnly = true)
	public List<SkinLesionPhotoListItem> getPhotosByLocation(
			Long patientId,
			Long locationId
	) {
		LesionLocation location = locationRepository
				.findByIdAndSkinLesionEpisode_Patient_Id(locationId, patientId)
				.orElseThrow(() ->
						new ApiException(ResponseCode.OBJECT_NOT_EXISTED)
				);

		return photoRepository
				.findAllByLesionLocation_IdOrderByCapturedAtDesc(location.getId())
				.stream()
				.map(photo -> new SkinLesionPhotoListItem(
						String.valueOf(photo.getId()),
						String.valueOf(photo.getSkinLesionEpisode().getId()),
						String.valueOf(location.getId()),
						String.valueOf(photo.getAttachment().getId()),
						photo.getCapturedAt(),
						photo.getProgressionStage(),
						photo.getItchScore(),
						photo.getPainScore(),
						photo.getBurningScore(),
						photo.getWhealCount(),
						photo.getLocalAuasScore(),
						photo.getImageUrl(),
						photo.getCreatedAt(),
						photo.getUpdatedAt(),
						new AttachmentInfoResponse(
								String.valueOf(photo.getAttachment().getId()),
								photo.getAttachment().getUrl()
						)
				))
				.toList();
	}

	@Transactional
	public SkinLesionPhotoCreateResponse updateLesionPhotoMilestone(
			Long patientId,
			Long photoId,
			SkinLesionPhotoUpdateRequest request
	) {
		SkinLesionPhoto photo = photoRepository
				.findByIdAndSkinLesionEpisode_Patient_Id(photoId, patientId)
				.orElseThrow(() ->
						new ApiException(ResponseCode.OBJECT_NOT_EXISTED)
				);

		if (request.milestone() != null) {
			if (!Set.of("start", "peak", "normal")
					.contains(request.milestone())) {
				throw new ApiException(
						ResponseCode.PARAMETER_VALUE_INVALID
				);
			}

			photo.setProgressionStage(request.milestone());
		}

		if (request.itchScore() != null) {
			photo.setItchScore(request.itchScore());
		}

		if (request.painScore() != null) {
			photo.setPainScore(request.painScore());
		}

		if (request.burnScore() != null) {
			photo.setBurningScore(request.burnScore());
		}

		if (request.hivesCount() != null) {
			photo.setWhealCount(request.hivesCount());
		}

		if (request.localAuas() != null) {
			photo.setLocalAuasScore(request.localAuas());
		}

		if (request.annotatedUrl() != null) {
			photo.setImageUrl(request.annotatedUrl());
		}

		SkinLesionPhoto saved = photoRepository.save(photo);

		return new SkinLesionPhotoCreateResponse(
				String.valueOf(saved.getId()),
				String.valueOf(saved.getSkinLesionEpisode().getId()),
				saved.getLesionLocation() == null
						? null
						: String.valueOf(saved.getLesionLocation().getId()),
				String.valueOf(saved.getAttachment().getId()),
				saved.getCapturedAt(),
				saved.getProgressionStage(),
				saved.getItchScore(),
				saved.getPainScore(),
				saved.getBurningScore(),
				saved.getWhealCount(),
				saved.getLocalAuasScore(),
				saved.getImageUrl(),
				saved.getCreatedAt(),
				saved.getUpdatedAt()
		);
	}

	@Transactional
	public void deleteLesionPhoto(Long patientId, Long photoId) {
		SkinLesionPhoto photo = photoRepository
				.findByIdAndSkinLesionEpisode_Patient_Id(photoId, patientId)
				.orElseThrow(() ->
						new ApiException(ResponseCode.OBJECT_NOT_EXISTED)
				);

		photoRepository.delete(photo);
	}

}
