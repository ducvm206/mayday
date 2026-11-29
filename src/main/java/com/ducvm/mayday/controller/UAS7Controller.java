package com.ducvm.mayday.controller;

import com.ducvm.mayday.dataset.CreateUAS7ScoreRequest;
import com.ducvm.mayday.dataset.UAS7EligibilityResponse;
import com.ducvm.mayday.dataset.UAS7ScoreResponse;
import com.ducvm.mayday.entity.Account;
import com.ducvm.mayday.exceptions.ApiException;
import com.ducvm.mayday.enums.ResponseCode;
import com.ducvm.mayday.repository.AccountRepository;
import com.ducvm.mayday.service.UAS7Service;
import com.ducvm.mayday.security.JwtService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Objects;

@RestController
@RequestMapping("/api/v1/uas7-scores")
@RequiredArgsConstructor
public class UAS7Controller extends BaseController {

	private static final long DOCTOR_ROLE_ID = 2L;
	private static final long PATIENT_ROLE_ID = 4L;

	private final UAS7Service uas7Service;
	private final JwtService jwtService;
	private final AccountRepository accountRepository;

	/**
	 * UAS701
	 * GET /api/v1/uas7-scores/eligibility
	 */
	@GetMapping("/eligibility")
	public ResponseEntity<?> checkEligibility(
			@RequestHeader(value = "Authorization", required = false)
			String authorization
	) {
		try {
			Account account = getAuthenticatedAccount(authorization);

			if (!Objects.equals(account.getRole().getId(), PATIENT_ROLE_ID)) {
				throw new ApiException(ResponseCode.NOT_ACCESS);
			}

			UAS7EligibilityResponse result =
					uas7Service.checkEligibility(account.getPersonId());

			return respond(
					HttpStatus.OK,
					ResponseCode.SUCCESS,
					ResponseCode.SUCCESS.getMessageVi(),
					result
			);

		} catch (ApiException e) {
			return handleApiException(e);
		}
	}

	/**
	 * UAS702
	 * POST /api/v1/uas7-scores
	 */
	@PostMapping
	public ResponseEntity<?> createScore(
			@RequestHeader(value = "Authorization", required = false)
			String authorization,

			@Valid @RequestBody
			CreateUAS7ScoreRequest request
	) {
		try {
			Account account = getAuthenticatedAccount(authorization);

			if (!Objects.equals(account.getRole().getId(), PATIENT_ROLE_ID)) {
				throw new ApiException(ResponseCode.NOT_ACCESS);
			}

			UAS7ScoreResponse result = uas7Service.createScore(
					account.getPersonId(),
					request
			);

			return respond(
					HttpStatus.CREATED,
					ResponseCode.SUCCESS,
					ResponseCode.SUCCESS.getMessageVi(),
					result
			);

		} catch (ApiException e) {
			return handleApiException(e);
		}
	}

	/**
	 * UAS704
	 * GET /api/v1/uas7-scores/patient/{patient_id}
	 */
	@GetMapping("/patient/{patient_id}")
	public ResponseEntity<?> getPatientScoreHistory(
			@RequestHeader(value = "Authorization", required = false)
			String authorization,

			@PathVariable("patient_id")
			String patientId
	) {
		try {
			Account account = getAuthenticatedAccount(authorization);

			Long targetPatientId;

			try {
				targetPatientId = Long.parseLong(patientId);
			} catch (NumberFormatException e) {
				throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
			}

			Long roleId = account.getRole().getId();

			// Patients can only view their own score history.
			if (Objects.equals(roleId, PATIENT_ROLE_ID)) {

				if (!Objects.equals(account.getPersonId(), targetPatientId)) {
					throw new ApiException(ResponseCode.NOT_ACCESS);
				}

			} else if (!Objects.equals(roleId, DOCTOR_ROLE_ID)) {
				throw new ApiException(ResponseCode.NOT_ACCESS);
			}

			List<UAS7ScoreResponse> result =
					uas7Service.getPatientScoreHistory(targetPatientId);

			return respond(
					HttpStatus.OK,
					ResponseCode.SUCCESS,
					ResponseCode.SUCCESS.getMessageVi(),
					result
			);

		} catch (ApiException e) {
			return handleApiException(e);
		}
	}

	/**
	 * Extracts the authenticated account from the Bearer token.
	 */
	private Account getAuthenticatedAccount(String authorization) {

		if (authorization == null ||
				!authorization.startsWith("Bearer ")) {
			throw new ApiException(ResponseCode.TOKEN_INVALID);
		}

		String token = authorization.substring(7);

		String username = jwtService.extractUsername(token);

		return accountRepository.findByUsername(username)
				.orElseThrow(() ->
						new ApiException(ResponseCode.TOKEN_INVALID));
	}
}
