package com.ducvm.mayday.controller;

import com.ducvm.mayday.dataset.*;
import com.ducvm.mayday.enums.ResponseCode;
import com.ducvm.mayday.enums.Roles;
import com.ducvm.mayday.exception.ApiException;
import com.ducvm.mayday.security.JwtService;
import com.ducvm.mayday.service.UserService;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;


@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class UserController extends BaseController {

	private final UserService userService;
	private final JwtService jwtService;

	// ==================== USER MANAGEMENT ====================

	@GetMapping("/users")
	public ResponseEntity<?> getUsers(
			@RequestHeader(value = "Authorization", required = false)
			String authorization,
			@ModelAttribute GetUsersRequest request) {

		ResponseEntity<?> authError = requireAdmin(authorization);
		if (authError != null) return authError;

		try {
			List<GetUsersResult> users = userService.getUsers(request);
			long total = userService.countUsers(request);

			Map<String, Object> body = new LinkedHashMap<>();
			body.put("code", String.valueOf(ResponseCode.SUCCESS.getCode()));
			body.put("message", ResponseCode.SUCCESS.getMessageVi());
			body.put("data", users);
			body.put("total", total);

			return ResponseEntity.ok(body);
		} catch (ApiException e) {
			return handleApiException(e);
		}
	}

	@GetMapping("/users/{id}")
	public ResponseEntity<?> getPatientUser(
			@RequestHeader(value = "Authorization", required = false)
			String authorization,
			@PathVariable Long id) {

		ResponseEntity<?> authError = requireAdmin(authorization);
		if (authError != null) return authError;

		try {
			GetPatientResult result = userService.getPatientUser(id);

			return respond(
					HttpStatus.OK,
					ResponseCode.SUCCESS,
					ResponseCode.SUCCESS.getMessageVi(),
					result
			);

		} catch (EntityNotFoundException e) {
			return respond(
					HttpStatus.NOT_FOUND,
					ResponseCode.OBJECT_NOT_EXISTED,
					ResponseCode.OBJECT_NOT_EXISTED.getMessageVi(),
					null
			);
		} catch (ApiException e) {
			return handleApiException(e);
		}
	}

	@PostMapping("/users")
	public ResponseEntity<?> createUser(
			@RequestHeader(value = "Authorization", required = false)
			String authorization,
			@RequestBody(required = false) CreateUserRequest request) {

		ResponseEntity<?> authError = requireAdmin(authorization);
		if (authError != null) return authError;
		if (request == null) return respond(HttpStatus.BAD_REQUEST, ResponseCode.PARAMETER_NOT_ENOUGH,
				ResponseCode.PARAMETER_NOT_ENOUGH.getMessageVi(), null);

		try {
			CreateUserResult result = userService.createUser(request);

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

	@PutMapping("/users/{id}")
	public ResponseEntity<?> updateUser(
			@RequestHeader(value = "Authorization", required = false)
			String authorization,
			@PathVariable Long id,
			@RequestBody(required = false) UpdateUserRequest request) {

		ResponseEntity<?> authError = requireAdmin(authorization);
		if (authError != null) return authError;

		try {
			if (isEmptyUpdate(request)) return respond(HttpStatus.BAD_REQUEST,
					ResponseCode.PARAMETER_NOT_ENOUGH, ResponseCode.PARAMETER_NOT_ENOUGH.getMessageVi(), null);
			String requester = jwtService.extractUsername(authorization.substring(7).trim());
			UpdateUserResult result = userService.updateUser(id, request, requester);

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

	@DeleteMapping("/users/{id}")
	public ResponseEntity<?> deleteUser(
			@RequestHeader(value = "Authorization", required = false)
			String authorization,
			@PathVariable Long id) {

		ResponseEntity<?> authError = requireAdmin(authorization);
		if (authError != null) return authError;

		try {
			String requester = jwtService.extractUsername(authorization.substring(7).trim());
			userService.deleteUser(id, requester);

			return respond(
					HttpStatus.OK,
					ResponseCode.SUCCESS,
					ResponseCode.SUCCESS.getMessageVi(),
					Map.of()
			);

		} catch (ApiException e) {
			return handleApiException(e);
		}
	}

	@PutMapping("/users/{id}/assign")
	public ResponseEntity<?> assignEmployee(
			@RequestHeader(value = "Authorization", required = false)
			String authorization,
			@PathVariable Long id,
			@RequestBody AssignEmployeeRequest request) {

		ResponseEntity<?> authError = requireAdmin(authorization);
		if (authError != null) return authError;

		try {
			AssignEmployeeResult result =
					userService.assignEmployee(id, request);

			return respond(
					HttpStatus.OK,
					ResponseCode.SUCCESS,
					"Phân công thành công",
					result
			);

		} catch (ApiException e) {
			return handleApiException(e);
		}
	}

	// ==================== AUTHORIZATION ====================

	private ResponseEntity<?> requireAdmin(String authorization) {

		if (authorization == null || !authorization.startsWith("Bearer ")) {
			return respond(
					HttpStatus.UNAUTHORIZED,
					ResponseCode.TOKEN_INVALID,
					ResponseCode.TOKEN_INVALID.getMessageVi(),
					null
			);
		}

		String token = authorization.substring(7).trim();

		if (!Objects.equals(
				jwtService.extractRoleId(token),
				Long.valueOf(Roles.ADMIN.getId()))) {

			return respond(
					HttpStatus.FORBIDDEN,
					ResponseCode.NOT_ACCESS,
					ResponseCode.NOT_ACCESS.getMessageVi(),
					null
			);
		}

		return null;
	}

	private boolean isEmptyUpdate(UpdateUserRequest request) {
		return request == null || (request.fullName() == null && request.gender() == null && request.roleId() == null
				&& request.isActive() == null && request.branchId() == null);
	}
}
