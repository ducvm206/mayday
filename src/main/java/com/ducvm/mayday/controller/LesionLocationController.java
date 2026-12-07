package com.ducvm.mayday.controller;

import com.ducvm.mayday.dataset.skin_lesion.LesionLocationCreateRequest;
import com.ducvm.mayday.dataset.skin_lesion.LesionLocationCreateResponse;
import com.ducvm.mayday.dataset.skin_lesion.LesionLocationListItem;
import com.ducvm.mayday.dataset.skin_lesion.LesionLocationUpdateRequest;
import com.ducvm.mayday.entity.Account;
import com.ducvm.mayday.enums.ResponseCode;
import com.ducvm.mayday.exceptions.ApiException;
import com.ducvm.mayday.repository.AccountRepository;
import com.ducvm.mayday.security.JwtService;
import com.ducvm.mayday.service.LesionLocationService;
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
public class LesionLocationController extends BaseController {

	private final LesionLocationService lesionLocationService;
	private final JwtService jwtService;
	private final AccountRepository accountRepository;

	@PostMapping("/lesion-locations")
	public ResponseEntity<Map<String, Object>> createLesionLocation(
			@RequestHeader("Authorization") String authorization,
			@Valid @RequestBody LesionLocationCreateRequest request
	) {
		Long patientId = getAccount(authorization).getPersonId();

		LesionLocationCreateResponse data =
				lesionLocationService.createLesionLocation(patientId, request);

		return respond(
				HttpStatus.CREATED,
				ResponseCode.SUCCESS,
				"Created successfully",
				data
		);
	}

	@GetMapping("/lesion-locations/episode/{episodeId}")
	public ResponseEntity<Map<String, Object>> getLocationsByEpisode(
			@RequestHeader("Authorization") String authorization,
			@PathVariable Long episodeId
	) {
		Long patientId = getAccount(authorization).getPersonId();

		List<LesionLocationListItem> data =
				lesionLocationService.getLocationsByEpisode(
						patientId,
						episodeId
				);

		return respond(
				HttpStatus.OK,
				ResponseCode.SUCCESS,
				"Retrieved successfully",
				data
		);
	}

	@PatchMapping("/lesion-locations/{id}")
	public ResponseEntity<Map<String, Object>> updateLesionLocation(
			@RequestHeader("Authorization") String authorization,
			@PathVariable Long id,
			@Valid @RequestBody LesionLocationUpdateRequest request
	) {
		Long patientId = getAccount(authorization).getPersonId();

		LesionLocationCreateResponse data =
				lesionLocationService.updateLesionLocation(
						patientId,
						id,
						request
				);

		return respond(
				HttpStatus.OK,
				ResponseCode.SUCCESS,
				"Updated successfully",
				data
		);
	}

	@DeleteMapping("/lesion-locations/{id}")
	public ResponseEntity<Map<String, Object>> deleteLesionLocation(
			@RequestHeader("Authorization") String authorization,
			@PathVariable Long id
	) {
		Long patientId = getAccount(authorization).getPersonId();

		lesionLocationService.deleteLesionLocation(patientId, id);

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
