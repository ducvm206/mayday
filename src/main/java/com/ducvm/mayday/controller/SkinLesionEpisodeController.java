package com.ducvm.mayday.controller;

import com.ducvm.mayday.dataset.skin_lesion.*;
import com.ducvm.mayday.entity.Account;
import com.ducvm.mayday.enums.ResponseCode;
import com.ducvm.mayday.enums.Roles;
import com.ducvm.mayday.exceptions.ApiException;
import com.ducvm.mayday.repository.AccountRepository;
import com.ducvm.mayday.security.JwtService;
import com.ducvm.mayday.service.SkinLesionEpisodeService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/v1/lesion-episodes")
public class SkinLesionEpisodeController extends BaseController {

	private final SkinLesionEpisodeService skinLesionEpisodeService;
	private final JwtService jwtService;
	private final AccountRepository accountRepository;

	private String getToken(String authorization) {
		if (authorization == null
				|| !authorization.startsWith("Bearer ")) {
			throw new ApiException(ResponseCode.TOKEN_INVALID);
		}

		return authorization.substring(7);
	}

	private Long getRoleId(String token) {
		return jwtService.extractRoleId(token);
	}

	private Account getAccount(String token) {
		String username = jwtService.extractUsername(token);

		return accountRepository.findByUsername(username)
				.orElseThrow(() ->
						new ApiException(ResponseCode.OBJECT_NOT_EXISTED)
				);
	}

	private void requirePatient(Long roleId) {
		if (!java.util.Objects.equals(
				roleId,
				(long) Roles.PATIENT.getId()
		)) {
			throw new ApiException(ResponseCode.NOT_ACCESS);
		}
	}

	private ResponseEntity<?> handleException(ApiException e) {
		if (e.getResponseCode() == ResponseCode.NOT_ACCESS) {
			return respond(
					HttpStatus.FORBIDDEN,
					ResponseCode.NOT_ACCESS,
					ResponseCode.NOT_ACCESS.getMessageVi(),
					null
			);
		}

		if (e.getResponseCode() == ResponseCode.TOKEN_INVALID) {
			return respond(
					HttpStatus.UNAUTHORIZED,
					ResponseCode.TOKEN_INVALID,
					ResponseCode.TOKEN_INVALID.getMessageVi(),
					null
			);
		}

		return handleApiException(e);
	}

	// GET /api/v1/lesion-episodes/my

	@GetMapping("/my")
	public ResponseEntity<?> getMyLesionEpisodes(
			@RequestHeader(value = "Authorization", required = false)
			String authorization,

			@RequestParam(name = "medical_record", required = false)
			String medicalRecord
	) {
		try {
			String token = getToken(authorization);

			requirePatient(getRoleId(token));

			Account account = getAccount(token);

			Long patientId = account.getPersonId();

			Long medicalRecordId = null;

			if (medicalRecord != null) {
				try {
					medicalRecordId = Long.valueOf(medicalRecord);
				} catch (NumberFormatException e) {
					throw new ApiException(
							ResponseCode.PARAMETER_VALUE_INVALID
					);
				}
			}

			List<SkinLesionEpisodeListItem> result =
					skinLesionEpisodeService.getMyLesionEpisodes(
							patientId,
							medicalRecordId
					);

			return respond(
					HttpStatus.OK,
					ResponseCode.SUCCESS,
					ResponseCode.SUCCESS.getMessageVi(),
					result
			);

		} catch (ApiException e) {
			return handleException(e);
		}
	}

	@PostMapping("/lesion-episodes")
	public ResponseEntity<Map<String, Object>> createLesionEpisode(
			@RequestHeader("Authorization") String authorization,
			@Valid @RequestBody SkinLesionEpisodeCreateRequest request
	) {
		// Obtain the authenticated patient's ID using your existing helpers.
		Long patientId = getAccount(authorization).getPersonId();

		SkinLesionEpisodeCreateResponse data =
				skinLesionEpisodeService.createLesionEpisode(patientId, request);

		return respond(
				HttpStatus.CREATED,
				ResponseCode.SUCCESS,
				"Tạo đợt tổn thương thành công",
				data
		);
	}

	@PatchMapping("/lesion-episodes/{id}")
	public ResponseEntity<Map<String, Object>> updateLesionEpisode(
			@RequestHeader("Authorization") String authorization,
			@PathVariable Long id,
			@RequestBody SkinLesionEpisodeUpdateRequest request
	) {
		Long patientId = getAccount(authorization).getPersonId();

		SkinLesionEpisodeCreateResponse data =
				skinLesionEpisodeService.updateLesionEpisode(
						patientId,
						id,
						request
				);

		return respond(
				HttpStatus.OK,
				ResponseCode.SUCCESS,
				"Cập nhật đợt tổn thương thành công",
				data
		);
	}

	@DeleteMapping("/lesion-episodes/{id}")
	public ResponseEntity<Map<String, Object>> deleteLesionEpisode(
			@RequestHeader("Authorization") String authorization,
			@PathVariable Long id
	) {
		Long patientId = getAccount(authorization).getPersonId();

		skinLesionEpisodeService.deleteLesionEpisode(patientId, id);

		return respond(
				HttpStatus.OK,
				ResponseCode.SUCCESS,
				"Deleted successfully",
				Map.of()
		);
	}

	@GetMapping("/lesion-episodes/{id}")
	public ResponseEntity<Map<String, Object>> getLesionEpisode(
			@RequestHeader("Authorization") String authorization,
			@PathVariable Long id
	) {
		Long patientId = getAccount(authorization).getPersonId();

		SkinLesionEpisodeDetailResponse data =
				skinLesionEpisodeService.getLesionEpisode(patientId, id);

		return respond(
				HttpStatus.OK,
				ResponseCode.SUCCESS,
				"Retrieved successfully",
				data
		);
	}

	
}
