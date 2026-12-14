package com.ducvm.mayday.service;

import com.ducvm.mayday.dataset.*;
import com.ducvm.mayday.entity.*;
import com.ducvm.mayday.enums.ResponseCode;
import com.ducvm.mayday.enums.Roles;
import com.ducvm.mayday.enums.Sex;
import com.ducvm.mayday.exception.ApiException;
import com.ducvm.mayday.repository.*;
import com.ducvm.mayday.util.Constant;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Service
public class UserService {

	@Autowired
	private AccountRepository accountRepository;

	@Autowired
	private EmployeeRepository employeeRepository;

	@Autowired
	private PatientRepository patientRepository;

	@Autowired
	private RoleRepository roleRepository;

	@Autowired
	private BranchRepository branchRepository;

	@Autowired
	private PasswordEncoder passwordEncoder;

	@Autowired
	private DepartmentRepository departmentRepository;

	@Autowired
	private RoomRepository roomRepository;

	@Autowired
	private PersonRepository personRepository;

	@Autowired
	private LoginSessionService loginSessionService;

	public List<GetUsersResult> getUsers(GetUsersRequest request) {

		int page = request.page() != null ? request.page() : 1;
		int limit = request.limit() != null ? request.limit() : 20;

		if (page < 1 || limit < 1 || limit > 1000
				|| (request.roleId() != null && request.roleId() <= 0)) {
			throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
		}

		Pageable pageable = PageRequest.of(page - 1, limit, Sort.by(Sort.Direction.ASC, "id"));

		Page<Account> accountPage;

		if (request.roleId() != null) {
			accountPage = accountRepository.findByRole_IdAndActiveTrue(
					request.roleId(), pageable
			);
		} else {
			accountPage = accountRepository.findByActiveTrue(pageable);
		}

		List<Long> employeeIds = accountPage.getContent()
				.stream()
				.map(Account::getPersonId)
				.filter(Objects::nonNull)
				.toList();

		Map<Long, Person> personMap = personRepository
				.findAllById(employeeIds)
				.stream()
				.collect(Collectors.toMap(Person::getId, person -> person));

		List<GetUsersResult> results = new ArrayList<>();

		for (Account account : accountPage.getContent()) {

			Person person = personMap.get(account.getPersonId());

			results.add(new GetUsersResult(
					account.getId(),
					person != null ? person.getFullName() : null,
					account.getUsername(),
					account.getRole().getId(),
					Boolean.TRUE.equals(account.getActive()) ? 1 : 0
			));
		}

		return results;
	}

	public GetPatientResult getPatientUser(Long id) {
		if (id == null || id <= 0) throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);

		Account account = accountRepository.findById(id)
				.orElseThrow(() ->
						new ApiException(ResponseCode.OBJECT_NOT_EXISTED));
		if (!Boolean.TRUE.equals(account.getActive())) {
			throw new ApiException(ResponseCode.OBJECT_NOT_EXISTED);
		}

		Person person = personRepository.findById(account.getPersonId())
				.orElseThrow(() ->
						new ApiException(ResponseCode.OBJECT_NOT_EXISTED));
		Patient patient = person instanceof Patient p ? p : null;

		return new GetPatientResult(
				account.getId(),
				person.getFullName(),
				account.getUsername(),
				account.getRole().getId(),
				apiGender(person.getSex()),
				person.getDateOfBirth() != null
						? person.getDateOfBirth().getYear()
						: null,
				patient != null ? patient.getOccupation() : null,
				patient != null ? patient.getEthnicity() : null,
				person.getAddress(),
				person.getWard(),
				person.getCity(),
				null,
				patient != null ? patient.getMedicalInsuranceNumber() : null,
				patient != null && patient.getMedicalInsuranceExpiry() != null
						? patient.getMedicalInsuranceExpiry().toString()
						: null,
				patient != null ? patient.getFamilyNameAndAddress() : null,
				patient != null ? patient.getFamilyPhoneNumber() : null,
				null
		);
	}

	public long countUsers(GetUsersRequest request) {

		if (request.roleId() != null) {
			return accountRepository.countByRole_IdAndActiveTrue(request.roleId());
		}

		return accountRepository.countByActiveTrue();
	}

	@Transactional
	public CreateUserResult createUser(CreateUserRequest req) {

		if (req.fullName() == null || req.fullName().isBlank()
				|| req.phone() == null || req.phone().isBlank()
				|| req.password() == null || req.roleId() == null) {
			throw new ApiException(ResponseCode.PARAMETER_NOT_ENOUGH);
		}

		if (!req.phone().matches(Constant.PHONE_NUMBER_REGEX)
				|| req.password().length() < Constant.PASSWORD_MIN_LENGTH
				|| req.password().length() > Constant.PASSWORD_MAX_LENGTH) {
			throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
		}

		int active = req.isActive() == null ? 1 : req.isActive();

		if (active != 0 && active != 1) {
			throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
		}

		if (accountRepository.existsByUsername(req.phone())) {
			throw new ApiException(ResponseCode.USER_EXISTED);
		}

		if (req.roleId() <= 0) {
			throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
		}
		Role role = roleRepository.findById(req.roleId())
				.orElseThrow(() ->
						new ApiException(ResponseCode.OBJECT_NOT_EXISTED));
		Roles roles = knownRole(req.roleId());
		if (roles == null) roles = Roles.PATIENT;
		if (roles == Roles.ADMIN) {
			throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
		}

		String sex = null;

		if (req.gender() != null && !req.gender().isBlank()) {
			sex = switch (req.gender().trim().toLowerCase()) {
				case "male" -> "Nam";
				case "female" -> "Nu";
				default -> throw new ApiException(
						ResponseCode.PARAMETER_VALUE_INVALID);
			};
		}

		Person person;

		if (roles == Roles.DOCTOR || roles == Roles.NURSE) {

			Branch branch = req.branchId() == null
					? branchRepository.findAll().stream()
						.filter(candidate -> Boolean.TRUE.equals(candidate.getStatus()))
						.findFirst().orElseThrow(() -> new ApiException(ResponseCode.OBJECT_NOT_EXISTED))
					: branchRepository.findById(req.branchId())
						.orElseThrow(() -> new ApiException(ResponseCode.OBJECT_NOT_EXISTED));

			if (!Boolean.TRUE.equals(branch.getStatus())) {
				throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
			}

			Employee employee = new Employee();
			employee.setBranch(branch);
			employee.setFullName(req.fullName().trim());
			employee.setPhone(req.phone());
			employee.setSex(sex);

			person = employeeRepository.save(employee);

		} else if (roles == Roles.PATIENT) {

			Patient patient = new Patient();
			patient.setFullName(req.fullName().trim());
			patient.setPhone(req.phone());
			patient.setSex(sex);

			person = patientRepository.save(patient);

		} else {
			throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
		}

		Account account = new Account();
		account.setPersonId(person.getId());
		account.setRole(role);
		account.setUsername(req.phone());
		account.setEncodedPassword(passwordEncoder.encode(req.password()));
		account.setActive(active == 1);

		try {
			accountRepository.saveAndFlush(account);
		} catch (DataIntegrityViolationException e) {
			String detail = NestedExceptionUtils.getMostSpecificCause(e).getMessage();
			if (detail != null && (detail.contains("uq_tai_khoan_ten_dang_nhap")
					|| detail.toLowerCase().contains("ten_dang_nhap"))) {
				throw new ApiException(ResponseCode.USER_EXISTED);
			}
			throw e;
		}

		return new CreateUserResult(
				account.getId(),
				person.getFullName(),
				account.getUsername(),
				role.getId(),
				active
		);
	}

	@Transactional
 	public UpdateUserResult updateUser(Long id, UpdateUserRequest req) {
		return updateUser(id, req, null);
	}

	@Transactional
	public UpdateUserResult updateUser(Long id, UpdateUserRequest req, String requesterUsername) {
		if (id == null || id <= 0) throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);

		Account account = accountRepository.findById(id)
				.orElseThrow(() ->
						new ApiException(ResponseCode.OBJECT_NOT_EXISTED));
		if (!Boolean.TRUE.equals(account.getActive())) {
			throw new ApiException(ResponseCode.OBJECT_NOT_EXISTED);
		}

		Person person;
		Roles currentRole = knownRole(account.getRole().getId());
		if (currentRole == null) currentRole = Roles.PATIENT;

		if (currentRole == Roles.PATIENT) {
			person = patientRepository.findById(account.getPersonId())
					.orElseThrow(() ->
							new ApiException(ResponseCode.OBJECT_NOT_EXISTED));
		} else {
			person = employeeRepository.findById(account.getPersonId())
					.orElseThrow(() ->
							new ApiException(ResponseCode.OBJECT_NOT_EXISTED));
		}

		// Update full name
		if (req.fullName() != null) {
			if (req.fullName().isBlank()) {
				throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
			}

			person.setFullName(req.fullName().trim());
		}

		// Update gender
		if (req.gender() != null) {
			if (!req.gender().equals("male") && !req.gender().equals("female")) {
				throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
			}

			person.setSex(req.gender().equals("male") ? "Nam" : "Nu");
		}

		// Update role
		if (req.roleId() != null) {

			if (req.roleId() <= 0) throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
			Role role = roleRepository.findById(req.roleId())
					.orElseThrow(() -> new ApiException(ResponseCode.OBJECT_NOT_EXISTED));
			Roles newRole = knownRole(req.roleId());
			if (newRole == null) newRole = currentRole;

			boolean currentIsPatient = currentRole == Roles.PATIENT;
			boolean newIsPatient = newRole == Roles.PATIENT;

			if (currentIsPatient != newIsPatient) {
				throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
			}

			account.setRole(role);
		}

		// Update employee branch
		if (person instanceof Employee employee && req.branchId() != null) {

			Branch branch = branchRepository.findById(req.branchId())
					.orElseThrow(() ->
							new ApiException(ResponseCode.OBJECT_NOT_EXISTED));

			if (!Boolean.TRUE.equals(branch.getStatus())) {
				throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
			}

			employee.setBranch(branch);
		}

		// Update account status
		if (req.isActive() != null) {
			if (req.isActive() != 0 && req.isActive() != 1) {
				throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
			}

			boolean disablingAdmin = currentRole == Roles.ADMIN && req.isActive() == 0;
			if (currentRole == Roles.ADMIN && disablingAdmin
					&& (account.getUsername().equals(requesterUsername)
						|| accountRepository.countByRole_IdAndActiveTrue(Long.valueOf(Roles.ADMIN.getId())) <= 1)) {
				throw new ApiException(ResponseCode.NOT_ACCESS);
			}
			account.setActive(req.isActive() == 1);
		}
		if (currentRole == Roles.ADMIN && req.roleId() != null
				&& newRoleFor(req.roleId()) != Roles.ADMIN
				&& (account.getUsername().equals(requesterUsername)
					|| accountRepository.countByRole_IdAndActiveTrue(Long.valueOf(Roles.ADMIN.getId())) <= 1)) {
			throw new ApiException(ResponseCode.NOT_ACCESS);
		}

		accountRepository.save(account);
		if (Boolean.FALSE.equals(account.getActive()) || req.roleId() != null) {
			loginSessionService.revokeAllForUsername(account.getUsername(), false);
		}

		return new UpdateUserResult(
				account.getId(),
				person.getFullName(),
				person.getPhone(),
				apiGender(person.getSex()),
				account.getRole().getId(),
				Boolean.TRUE.equals(account.getActive()) ? 1 : 0,
				person instanceof Employee employee
						? employee.getBranch().getId()
						: null
		);
	}

	@Transactional
	public void deleteUser(Long id) { deleteUser(id, null); }

	@Transactional
	public void deleteUser(Long id, String requesterUsername) {
		if (id == null || id <= 0) throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);

		Account account = accountRepository.findById(id)
				.orElseThrow(() ->
						new ApiException(ResponseCode.OBJECT_NOT_EXISTED));
		if (!Boolean.TRUE.equals(account.getActive())) {
			throw new ApiException(ResponseCode.OBJECT_NOT_EXISTED);
		}

		Long personId = account.getPersonId();

		Roles role = knownRole(account.getRole().getId());
		if (role == null) role = Roles.PATIENT;
		if (role == Roles.ADMIN && (account.getUsername().equals(requesterUsername)
				|| accountRepository.countByRole_IdAndActiveTrue(Long.valueOf(Roles.ADMIN.getId())) <= 1)) {
			throw new ApiException(ResponseCode.NOT_ACCESS);
		}
		// Retain the account and phone for auditability and duplicate protection.
		account.setActive(false);
		accountRepository.save(account);
		loginSessionService.revokeAllForUsername(account.getUsername(), false);
		return;
	}

	@Transactional
	public AssignEmployeeResult assignEmployee(Long userId, AssignEmployeeRequest request) {

		if (request.branchId() == null || request.departmentId() == null) {
			throw new ApiException(ResponseCode.PARAMETER_NOT_ENOUGH);
		}

		Account account = accountRepository.findById(userId)
				.orElseThrow(() -> new ApiException(ResponseCode.OBJECT_NOT_EXISTED));

		Roles role = getRoleEnum(account.getRole().getId());

		if (role == Roles.PATIENT) {
			throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
		}

		Employee employee = employeeRepository.findById(account.getPersonId())
				.orElseThrow(() -> new ApiException(ResponseCode.OBJECT_NOT_EXISTED));

		Branch branch = branchRepository.findById(request.branchId())
				.orElseThrow(() -> new ApiException(ResponseCode.OBJECT_NOT_EXISTED));

		if (!Boolean.TRUE.equals(branch.getStatus())) {
			throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
		}

		Department department = departmentRepository.findById(request.departmentId())
				.orElseThrow(() -> new ApiException(ResponseCode.OBJECT_NOT_EXISTED));

		Room room = null;

		if (request.roomId() != null) {
			room = roomRepository.findById(request.roomId())
					.orElseThrow(() -> new ApiException(ResponseCode.OBJECT_NOT_EXISTED));
		}

		employee.setBranch(branch);
		employeeRepository.save(employee);

		return new AssignEmployeeResult(
				account.getId(),
				branch.getId(),
				department.getId(),
				room != null ? room.getId() : null
		);
	}

	@Transactional
	public CreateRoleResult createRole(CreateRoleRequest request) {
		if (request == null || request.name() == null || request.name().isBlank()) {
			throw new ApiException(ResponseCode.PARAMETER_NOT_ENOUGH);
		}

		String name = request.name().trim();
		String displayName = request.displayName() == null || request.displayName().isBlank()
				? name : request.displayName().trim();

		if (!name.matches("[a-z][a-z0-9_]{0,49}") || displayName.length() > 100
				|| (request.parentRoleId() != null && request.parentRoleId() <= 0)) {
			throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
		}

		if (roleRepository.existsByNameIgnoreCase(name)
				|| java.util.Set.of("admin", "doctor", "patient").contains(name)) {
			throw new ApiException(ResponseCode.USER_EXISTED);
		}
		if (request.parentRoleId() != null && !roleRepository.existsById(request.parentRoleId())) {
			throw new ApiException(ResponseCode.OBJECT_NOT_EXISTED);
		}

		Role role = new Role();
		role.setName(name);
		role.setDisplayName(displayName);
		role.setDescription(request.description());

		try {
			role = roleRepository.saveAndFlush(role);
		} catch (DataIntegrityViolationException duplicate) {
			throw new ApiException(ResponseCode.USER_EXISTED);
		}

		return new CreateRoleResult(
				role.getId(),
				role.getName(),
				role.getDisplayName(),
				role.getDescription(),
				request.parentRoleId()
		);
	}

	@Transactional(readOnly = true)
	public List<GetRolesResult> getRoles() {
		return roleRepository.findAll()
				.stream()
				.map(role -> new GetRolesResult(
						role.getId(),
						apiRoleName(role),
						role.getDescription(),
						null
				))
				.toList();
	}

	private Roles getRoleEnum(Long roleId) {
		try {
			return Roles.fromId(Math.toIntExact(roleId));
		} catch (IllegalArgumentException | ArithmeticException e) {
			throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
		}
	}

	private Roles knownRole(Long roleId) {
		try {
			return Roles.fromId(Math.toIntExact(roleId));
		} catch (IllegalArgumentException | ArithmeticException e) {
			return null;
		}
	}

	private Roles newRoleFor(Long roleId) {
		return knownRole(roleId);
	}

	private String apiGender(String databaseGender) {
		return Sex.fromValue(databaseGender).map(Sex::getApiValue).orElse(databaseGender);
	}

	private String apiRoleName(Role role) {
		Roles systemRole = knownRole(role.getId());
		if (systemRole == null) return role.getName();
		return switch (systemRole) {
			case DOCTOR -> "doctor";
			case PATIENT -> "patient";
			case NURSE -> "nurse";
			default -> systemRole.getName();
		};
	}
}
