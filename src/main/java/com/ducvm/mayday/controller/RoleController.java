package com.ducvm.mayday.controller;

import com.ducvm.mayday.service.UserService;
import com.ducvm.mayday.security.JwtService;
import com.ducvm.mayday.exception.ApiException;
import com.ducvm.mayday.enums.ResponseCode;
import com.ducvm.mayday.enums.Roles;
import com.ducvm.mayday.dataset.*;
import lombok.RequiredArgsConstructor;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;
import java.util.Objects;


@RestController
@RequestMapping("/api/roles")
@RequiredArgsConstructor
public class RoleController extends BaseController {

	private final UserService userService;
	private final JwtService jwtService;

	@PostMapping
	public ResponseEntity<?> createRole(
			@RequestHeader(value = "Authorization", required = false)
			String authorization,
			@RequestBody(required = false) CreateRoleRequest request) {

		if (authorization == null || !authorization.startsWith("Bearer ")) {
			return respond(
					HttpStatus.UNAUTHORIZED,
					ResponseCode.TOKEN_INVALID,
					ResponseCode.TOKEN_INVALID.getMessageVi(),
					null
			);
		}
		if (request == null) return respond(HttpStatus.BAD_REQUEST, ResponseCode.PARAMETER_NOT_ENOUGH,
				ResponseCode.PARAMETER_NOT_ENOUGH.getMessageVi(), null);

		try {
			if (request == null) throw new ApiException(ResponseCode.PARAMETER_NOT_ENOUGH);
			String token = authorization.substring(7);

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

			CreateRoleResult result = userService.createRole(request);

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

	@GetMapping
	public ResponseEntity<?> getRoles(
			@RequestHeader(value = "Authorization", required = false)
			String authorization) {

		if (authorization == null || !authorization.startsWith("Bearer ")) {
			return respond(
					HttpStatus.UNAUTHORIZED,
					ResponseCode.TOKEN_INVALID,
					ResponseCode.TOKEN_INVALID.getMessageVi(),
					null
			);
		}

		try {
			String token = authorization.substring(7);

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

			List<GetRolesResult> result = userService.getRoles();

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
}


