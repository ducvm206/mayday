package com.ducvm.mayday.controller;

import com.ducvm.mayday.dataset.medical_record.*;
import com.ducvm.mayday.entity.Account;
import com.ducvm.mayday.entity.Employee;
import com.ducvm.mayday.enums.ResponseCode;
import com.ducvm.mayday.enums.Roles;
import com.ducvm.mayday.exception.ApiException;
import com.ducvm.mayday.repository.AccountRepository;
import com.ducvm.mayday.repository.EmployeeRepository;
import com.ducvm.mayday.security.JwtService;
import com.ducvm.mayday.service.MedicalRecordService;

import lombok.RequiredArgsConstructor;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Objects;

@RestController
@RequiredArgsConstructor
@RequestMapping({"/api/v1/medical_records", "/api/medical_records"})
public class MedicalRecordController extends BaseController {

	private final MedicalRecordService medicalRecordService;
	private final JwtService jwtService;
	private final AccountRepository accountRepository;
	private final EmployeeRepository employeeRepository;

	// =========================================================
	// Authentication helpers
	// =========================================================

	private String getToken(String authorization) {
		if (authorization == null || !authorization.startsWith("Bearer ")) {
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

	private void requireRole(Long roleId, Roles role) {
		if (!Objects.equals(roleId, (long) role.getId())) {
			throw new ApiException(ResponseCode.NOT_ACCESS);
		}
	}

	private void requireDoctor(Long roleId) {
		requireRole(roleId, Roles.DOCTOR);
	}

	private void requireDoctorOrPatient(Long roleId) {
		if (!Objects.equals(roleId, (long) Roles.DOCTOR.getId())
				&& !Objects.equals(roleId, (long) Roles.PATIENT.getId())) {
			throw new ApiException(ResponseCode.NOT_ACCESS);
		}
	}

	private Long getDoctorId(Account account) {
		Employee employee = employeeRepository.findById(account.getPersonId())
				.orElseThrow(() ->
						new ApiException(ResponseCode.OBJECT_NOT_EXISTED)
				);

		return employee.getId();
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

	// =========================================================
	// GET /all
	// =========================================================

	@GetMapping("/all")
	public ResponseEntity<?> getAllMedicalRecords(
			@RequestHeader(value = "Authorization", required = false)
			String authorization,

			@RequestParam(required = false)
			String status,

			@RequestParam(defaultValue = "0")
			int page,

			@RequestParam(defaultValue = "10")
			int limit
	) {
		try {
			String token = getToken(authorization);
			requireDoctor(getRoleId(token));

			if (page < 0 || limit < 1) {
				throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
			}

			Pageable pageable = PageRequest.of(
					page,
					limit,
					Sort.by(Sort.Direction.DESC, "id")
			);

			Page<MedicalRecordListItem> result =
					medicalRecordService.getAllMedicalRecords(status, pageable);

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

	// =========================================================
	// GET /{id}
	// =========================================================

	@GetMapping("/{id}")
	public ResponseEntity<?> getMedicalRecord(
			@RequestHeader(value = "Authorization", required = false)
			String authorization,

			@PathVariable Long id
	) {
		try {
			String token = getToken(authorization);
			requireDoctor(getRoleId(token));

			MedicalRecordResponse result =
					medicalRecordService.getMedicalRecord(id);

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

	// =========================================================
	// GET /{id}/summary
	// =========================================================

	@GetMapping("/{id}/summary")
	public ResponseEntity<?> getMedicalRecordSummary(
			@RequestHeader(value = "Authorization", required = false)
			String authorization,

			@PathVariable Long id
	) {
		try {
			String token = getToken(authorization);
			requireDoctor(getRoleId(token));

			MedicalRecordSummaryResponse result =
					medicalRecordService.getMedicalRecordSummary(id);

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

	// =========================================================
	// GET /patients/{id}/history
	// =========================================================

	@GetMapping("/patients/{id}/history")
	public ResponseEntity<?> getPatientMedicalRecordHistory(
			@RequestHeader(value = "Authorization", required = false)
			String authorization,

			@PathVariable Long id
	) {
		try {
			String token = getToken(authorization);
			Long roleId = getRoleId(token);

			if (Objects.equals(roleId, (long) Roles.PATIENT.getId())) {
				Account account = getAccount(token);

				if (!Objects.equals(account.getPersonId(), id)) {
					throw new ApiException(ResponseCode.NOT_ACCESS);
				}
			} else {
				requireDoctor(roleId);
			}

			var result =
					medicalRecordService.getPatientMedicalRecordHistory(id);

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

	// =========================================================
	// POST /
	// =========================================================

	@PostMapping
	public ResponseEntity<?> createMedicalRecord(
			@RequestHeader(value = "Authorization", required = false)
			String authorization,

			@RequestBody CreateMedicalRecordRequest request
	) {
		try {
			String token = getToken(authorization);
			Long roleId = getRoleId(token);

			requireDoctorOrPatient(roleId);

			Long patientId;

			if (Objects.equals(roleId, (long) Roles.PATIENT.getId())) {
				Account account = getAccount(token);
				patientId = account.getPersonId();
			} else {
				patientId = request.patientId();

				if (patientId == null) {
					throw new ApiException(
							ResponseCode.PARAMETER_NOT_ENOUGH
					);
				}
			}

			Account actor = getAccount(token);

			MedicalRecordCreatedResponse result =
					medicalRecordService.createMedicalRecord(
							patientId,
							request.templateId() == null ? null : request.templateId().asText(),
							request.recordType(),
							request.answers(),
							actor.getPersonId()
					);

			return respond(
					HttpStatus.CREATED,
					ResponseCode.SUCCESS,
					"Tạo hồ sơ bệnh án thành công",
					result
			);

		} catch (ApiException e) {
			return handleException(e);
		}
	}

	// =========================================================
	// POST /{id}/accept
	// =========================================================

	@PostMapping("/{id}/accept")
	public ResponseEntity<?> acceptMedicalRecord(
			@RequestHeader(value = "Authorization", required = false)
			String authorization,

			@PathVariable Long id
	) {
		try {
			String token = getToken(authorization);
			Long roleId = getRoleId(token);

			requireDoctor(roleId);

			Account account = getAccount(token);
			Long doctorId = getDoctorId(account);

			AcceptMedicalRecordResponse result =
					medicalRecordService.acceptMedicalRecord(id, doctorId);

			return respond(
					HttpStatus.OK,
					ResponseCode.SUCCESS,
					"Tiếp nhận bệnh án thành công",
					result
			);

		} catch (ApiException e) {
			return handleException(e);
		}
	}

	// =========================================================
	// PUT /{id}
	// =========================================================

	@PutMapping("/{id}")
	public ResponseEntity<?> finalizeMedicalRecord(
			@RequestHeader(value = "Authorization", required = false)
			String authorization,

			@PathVariable Long id,

			@RequestBody UpdateMedicalRecordStatusRequest request
	) {
		try {
			String token = getToken(authorization);
			Long roleId = getRoleId(token);

			requireDoctor(roleId);

			Account account = getAccount(token);
			Long doctorId = getDoctorId(account);

			MedicalRecordResponse result = medicalRecordService.finalizeMedicalRecord(
					id,
					doctorId,
					request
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

	@DeleteMapping("/{id}")
	public ResponseEntity<?> deleteMedicalRecord(
			@PathVariable Long id,
			@RequestHeader("Authorization") String authorization,
			@Valid @RequestBody CancelMedicalRecordRequest request
	) {
		try {
			String token = getToken(authorization);
			requireRole(getRoleId(token), Roles.ADMIN);
			Account account = getAccount(token);

			medicalRecordService.cancelMedicalRecord(id, account.getPersonId(), request.reason());

			return respond(
					HttpStatus.OK,
					ResponseCode.SUCCESS,
					"Medical record cancelled successfully",
					null
			);

		} catch (ApiException e) {
			return handleApiException(e);
		}
	}

	// =========================================================
	// Request payload
	// =========================================================

}
