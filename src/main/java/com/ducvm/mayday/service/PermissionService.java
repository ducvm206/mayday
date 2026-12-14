package com.ducvm.mayday.service;

import com.ducvm.mayday.dataset.*;
import com.ducvm.mayday.entity.Permission;
import com.ducvm.mayday.entity.Role;
import com.ducvm.mayday.entity.RolePermission;
import com.ducvm.mayday.entity.RolePermissionId;
import com.ducvm.mayday.enums.ResponseCode;
import com.ducvm.mayday.exception.ApiException;
import com.ducvm.mayday.repository.PermissionRepository;
import com.ducvm.mayday.repository.RolePermissionRepository;
import com.ducvm.mayday.repository.RoleRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class PermissionService {

	@Autowired
	private RoleRepository roleRepository;

	@Autowired
	private PermissionRepository permissionRepository;

	@Autowired
	private RolePermissionRepository rolePermissionRepository;

	@Transactional
	public CreatePermissionResult createPermission(CreatePermissionRequest request) {

		if (request == null || request.name() == null || request.name().isEmpty()) {
			throw new ApiException(ResponseCode.PARAMETER_NOT_ENOUGH);
		}
		if (request.name().isBlank()) throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);

		String name = request.name().trim();

		if (name.length() > 100 || !name.matches("[a-z][a-z0-9_]{0,49}")
				|| name.toLowerCase().contains("<script")
				|| request.description() != null && (request.description().length() > 500
						|| request.description().toLowerCase().contains("<script"))) {
			throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
		}

		if (permissionRepository.existsByName(name)) {
			throw new ApiException(ResponseCode.USER_EXISTED);
		}

		Permission permission = new Permission();
		permission.setName(name);
		permission.setDescription(request.description());

		try {
			permission = permissionRepository.saveAndFlush(permission);
			// Timestamp columns are populated by PostgreSQL and are intentionally
			// read-only to Hibernate, so reload them for the creation response.
			permission = permissionRepository.findById(permission.getId()).orElse(permission);
		} catch (DataIntegrityViolationException integrityFailure) {
			// Only translate the unique-name constraint. Other database failures
			// must remain visible instead of being reported as a duplicate name.
			if (isDuplicateKey(integrityFailure)) {
				throw new ApiException(ResponseCode.USER_EXISTED);
			}
			throw integrityFailure;
		}

		return new CreatePermissionResult(
				permission.getId(),
				permission.getName(),
				permission.getDescription(),
				permission.getCreatedAt(),
				permission.getUpdatedAt()
		);
	}

	private boolean isDuplicateKey(Throwable error) {
		for (Throwable cause = error; cause != null; cause = cause.getCause()) {
			if (cause instanceof org.hibernate.exception.ConstraintViolationException violation) {
				return "uq_quyen_han_ten".equalsIgnoreCase(violation.getConstraintName());
			}
			if (cause instanceof java.sql.SQLException sql && "23505".equals(sql.getSQLState())) {
				return sql.getMessage() != null && sql.getMessage().toLowerCase().contains("uq_quyen_han_ten");
			}
		}
		return false;
	}

	@Transactional(readOnly = true)
	public List<GetPermissionsResult> getPermissions() {
		return permissionRepository.findAll()
				.stream()
				.map(permission -> new GetPermissionsResult(
						permission.getId(),
						permission.getName(),
						permission.getDescription(),
						permission.getCreatedAt(),
						permission.getUpdatedAt()
				))
				.toList();
	}

	@Transactional
	public UpdatePermissionResult updatePermission(
			Long id,
			UpdatePermissionRequest request) {
		if (id == null || id <= 0) throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
		if (request == null) throw new ApiException(ResponseCode.PARAMETER_NOT_ENOUGH);

		if (request.name() == null && request.description() == null) {
			throw new ApiException(ResponseCode.PARAMETER_NOT_ENOUGH);
		}

		Permission permission = permissionRepository.findById(id)
				.orElseThrow(() ->
						new ApiException(ResponseCode.OBJECT_NOT_EXISTED));

		if (request.name() != null) {
			if (request.name().isBlank()) {
				throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
			}

			String name = request.name().trim();

			if (name.length() > 100 || !name.matches("[a-z][a-z0-9_]{0,49}")
					|| name.toLowerCase().contains("<script")) {
				throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
			}

			if (permissionRepository.existsByNameAndIdNot(name, id)) {
				throw new ApiException(ResponseCode.USER_EXISTED);
			}

			permission.setName(name);
		}

		if (request.description() != null) {
			if (request.description().length() > 500
					|| request.description().toLowerCase().contains("<script")) {
				throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
			}
			permission.setDescription(request.description());
		}

		permission = permissionRepository.save(permission);

		return new UpdatePermissionResult(
				permission.getId(),
				permission.getName(),
				permission.getDescription(),
				permission.getCreatedAt(),
				permission.getUpdatedAt()
		);
	}

	@Transactional
	public void deletePermission(Long id) {
		if (id == null || id <= 0) throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
		Permission permission = permissionRepository.findById(id)
				.orElseThrow(() ->
						new ApiException(ResponseCode.OBJECT_NOT_EXISTED));

		permission.getRoles().clear();
		permissionRepository.delete(permission);
	}

	@Transactional
	public void assignPermissions(AssignPermissionsRequest request) {
		if (request == null || request.roleId() == null || request.permissions() == null) {
			throw new ApiException(ResponseCode.PARAMETER_NOT_ENOUGH);
		}
		if (request.permissions().isEmpty() || request.permissions().size() > 100) {
			throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
		}
		if (request.roleId() <= 0 || request.permissions().stream().anyMatch(id -> id == null || id <= 0)) {
			throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
		}

		Role role = roleRepository.findById(request.roleId())
				.orElseThrow(() ->
						new ApiException(ResponseCode.OBJECT_NOT_EXISTED));

		List<Long> permissionIds = request.permissions().stream()
				.distinct()
				.toList();

		List<Permission> permissions =
				permissionRepository.findAllById(permissionIds);

		if (permissions.size() != permissionIds.size()) {
			throw new ApiException(ResponseCode.OBJECT_NOT_EXISTED);
		}

		Set<Long> existingPermissionIds = role.getPermissions().stream()
				.map(rp -> rp.getPermission().getId())
				.collect(Collectors.toSet());

		for (Permission permission : permissions) {
			if (existingPermissionIds.contains(permission.getId())) {
				continue;
			}

			RolePermission rolePermission = new RolePermission();

			RolePermissionId id = new RolePermissionId();
			id.setRoleId(role.getId());
			id.setPermissionId(permission.getId());

			rolePermission.setId(id);
			rolePermission.setRole(role);
			rolePermission.setPermission(permission);

			role.getPermissions().add(rolePermission);
		}

		roleRepository.save(role);
	}

	@Transactional(readOnly = true)
	public List<GetRolePermissionsResult> getRolePermissions(Long roleId) {
		if (roleId == null || roleId <= 0) throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);

		if (!roleRepository.existsById(roleId)) {
			throw new ApiException(ResponseCode.OBJECT_NOT_EXISTED);
		}

		return rolePermissionRepository.findByRole_Id(roleId)
				.stream()
				.map(rp -> new GetRolePermissionsResult(
						rp.getPermission().getId(),
						rp.getPermission().getName(),
						rp.getPermission().getDescription(),
						rp.getAssignedAt(),
						rp.getRole().getId() + ":" + rp.getPermission().getId()
				))
				.toList();
	}

	@Transactional
	public void revokePermission(Long roleId, Long permissionId) {
		if (roleId == null || permissionId == null || roleId <= 0 || permissionId <= 0) {
			throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
		}
		if (roleId == 1L) throw new ApiException(ResponseCode.NOT_ACCESS);

		RolePermissionId id = new RolePermissionId();
		id.setRoleId(roleId);
		id.setPermissionId(permissionId);

		RolePermission rolePermission = rolePermissionRepository.findById(id)
				.orElseThrow(() ->
						new ApiException(ResponseCode.OBJECT_NOT_EXISTED));

		rolePermissionRepository.delete(rolePermission);
	}
}
