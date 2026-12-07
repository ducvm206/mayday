package com.ducvm.mayday.controller;

import com.ducvm.mayday.dataset.skin_lesion.SkinLesionPhotoCreateRequest;
import com.ducvm.mayday.dataset.skin_lesion.SkinLesionPhotoCreateResponse;
import com.ducvm.mayday.dataset.skin_lesion.SkinLesionPhotoListItem;
import com.ducvm.mayday.dataset.skin_lesion.SkinLesionPhotoUpdateRequest;
import com.ducvm.mayday.entity.Account;
import com.ducvm.mayday.enums.ResponseCode;
import com.ducvm.mayday.exceptions.ApiException;
import com.ducvm.mayday.repository.AccountRepository;
import com.ducvm.mayday.security.JwtService;
import com.ducvm.mayday.service.LesionPhotoService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class LesionPhotoController extends BaseController {

	private final LesionPhotoService lesionPhotoService;
	private final JwtService jwtService;
	private final AccountRepository accountRepository;

	@PostMapping("/lesion-photos")
	public ResponseEntity<Map<String, Object>> createLesionPhoto(
			@RequestHeader("Authorization") String authorization,
			@Valid @RequestBody SkinLesionPhotoCreateRequest request
	) {
		Long patientId = getAccount(authorization).getPersonId();

		SkinLesionPhotoCreateResponse data =
				lesionPhotoService.createLesionPhoto(patientId, request);

		return respond(
				HttpStatus.CREATED,
				ResponseCode.SUCCESS,
				"Photo saved successfully",
				data
		);
	}

	@GetMapping("/lesion-photos/location/{locationId}")
	public ResponseEntity<Map<String, Object>> getPhotosByLocation(
			@RequestHeader("Authorization") String authorization,
			@PathVariable Long locationId
	) {
		Long patientId = getAccount(authorization).getPersonId();

		List<SkinLesionPhotoListItem> data =
				lesionPhotoService.getPhotosByLocation(patientId, locationId);

		return respond(
				HttpStatus.OK,
				ResponseCode.SUCCESS,
				"Retrieved successfully",
				data
		);
	}

	@PatchMapping("/lesion-photos/{id}/milestone")
	public ResponseEntity<Map<String, Object>> updateLesionPhotoMilestone(
			@RequestHeader("Authorization") String authorization,
			@PathVariable Long id,
			@Valid @RequestBody SkinLesionPhotoUpdateRequest request
	) {
		Long patientId = getAccount(authorization).getPersonId();

		SkinLesionPhotoCreateResponse data =
				lesionPhotoService.updateLesionPhotoMilestone(
						patientId, id, request
				);

		return respond(
				HttpStatus.OK,
				ResponseCode.SUCCESS,
				"Updated successfully",
				data
		);
	}

	@DeleteMapping("/lesion-photos/{id}")
	public ResponseEntity<Map<String, Object>> deleteLesionPhoto(
			@RequestHeader("Authorization") String authorization,
			@PathVariable Long id
	) {
		Long patientId = getAccount(authorization).getPersonId();

		lesionPhotoService.deleteLesionPhoto(patientId, id);

		return respond(
				HttpStatus.OK,
				ResponseCode.SUCCESS,
				"Deleted successfully",
				Map.of()
		);
	}

	private Account getAccount(String token) {
		String username = jwtService.extractUsername(token);

		return accountRepository.findByUsername(username)
				.orElseThrow(() ->
						new ApiException(ResponseCode.OBJECT_NOT_EXISTED)
				);
	}
}
