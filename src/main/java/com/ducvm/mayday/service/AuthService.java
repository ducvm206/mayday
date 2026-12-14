package com.ducvm.mayday.service;

import com.ducvm.mayday.config.MutableClock;
import com.ducvm.mayday.dataset.*;
import com.ducvm.mayday.entity.*;
import com.ducvm.mayday.enums.Roles;
import com.ducvm.mayday.enums.Sex;
import com.ducvm.mayday.exception.InvalidFieldException;
import com.ducvm.mayday.exception.InvalidOtpException;
import com.ducvm.mayday.exception.UserExistedException;
import com.ducvm.mayday.repository.*;
import com.ducvm.mayday.security.JwtService;
import com.ducvm.mayday.util.Constant;
import com.ducvm.mayday.util.SmsSender;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityNotFoundException;
import jakarta.persistence.PersistenceContext;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Service;

import org.springframework.security.access.AccessDeniedException;

import java.time.Instant;

@Service
public class AuthService {
	/**
	 * Account repository.
	 */
	@Autowired
	private AccountRepository accountRepository;
	/**
	 * Patient repository.
	 */
	@Autowired
	private PatientRepository patientRepository;
	/**
	 * Role repository.
	 */
	@Autowired
	private RoleRepository roleRepository;
	/**
	 * Branch repository.
	 */
	@Autowired
	private BranchRepository branchRepository;
	/**
	 * Clinic repository.
	 */
	@Autowired
	private RoomRepository roomRepository;
	/**
	 * Department repository.
	 */
	@Autowired
	private DepartmentRepository departmentRepository;
	/**
	 * Employee repository.
	 */
	@Autowired
	private EmployeeRepository employeeRepository;
	/**
	 * Person repository.
	 */
	@Autowired
	private PersonRepository personRepository;
	/**
	 * Password encoder.
	 */
	@Autowired
	private PasswordEncoder passwordEncoder;
	/**
	 * JWT service.
	 */
	@Autowired
	private JwtService jwtService;
	/**
	 * Authentication manager.
	 */
	@Autowired
	private AuthenticationManager authenticationManager;
	/**
	 * Persistent login session and refresh-token service.
	 */
	@Autowired
	private LoginSessionService loginSessionService;
	/**
	 * OTP sending service.
	 */
	@Autowired
	private OtpService otpService;
	/**
	 * SMS sending module.
	 */
	@Autowired
	private SmsSender smsSender;
	/**
	 * Entity manager.
	 */
	@PersistenceContext
	private EntityManager entityManager;

	@Autowired
	private MutableClock clock;


	/**
	 * Signup a new patient.
	 */

	@Transactional
	public SignupResult signup(SignupRequest req) {
		String phone = req.getPhone().trim();

		if (accountRepository.existsByUsername(phone)) {
			throw new UserExistedException("Phone already registered");
		}

		Role role = roleRepository.findByName(Roles.PATIENT.getName())
				.orElseThrow(() -> new IllegalStateException("Patient role not found"));

		Sex sex = Sex.fromValue(req.getGender())
				.orElse(null);

		Patient patient = new Patient();
		patient.setFullName(req.getFullName().trim());
		patient.setPhone(phone);
		patient.setSex(sex == null ? null : sex.getDatabaseValue());

		patient = patientRepository.save(patient);

		Account account = new Account();
		account.setPersonId(patient.getId());
		account.setRole(role);
		account.setUsername(phone);
		account.setEncodedPassword(passwordEncoder.encode(req.getPassword()));
		account.setActive(true);

		try {
			account = accountRepository.saveAndFlush(account);
		} catch (DataIntegrityViolationException e) {
			String msg = NestedExceptionUtils.getMostSpecificCause(e).getMessage();

			if (msg != null && msg.contains("uq_tai_khoan_ten_dang_nhap")) {
				throw new UserExistedException("Phone already registered");
			}

			throw e;
		}

		//entityManager.refresh(account);

		return new SignupResult(
				patient.getId(),
				patient.getFullName(),
				phone,
				sex == null ? null : sex.getApiValue(),
				role.getId(),
				account.getActive(),
				Instant.now(clock)
		);
	}


	/**
	 * Login to a patient account.
	 */
	@Transactional
	public LoginResult login(LoginRequest req) {
		Account account = requireActiveAccount(req.getPhone().trim());

		Authentication auth = authenticationManager.authenticate(
				new UsernamePasswordAuthenticationToken(account.getUsername(), req.getPassword()));
		SessionTokens tokens = loginSessionService.openSession((UserDetails) auth.getPrincipal());

		Person person = personRepository.findById(account.getPersonId())
				.orElseThrow(() -> new UsernameNotFoundException("Person not found"));

		return new LoginResult(tokens.accessToken(), tokens.refreshToken(), person.getId(), person.getFullName(),
				account.getUsername(), account.getRole().getId());
	}

	public SessionTokens refresh(String refreshToken) {
		return loginSessionService.rotate(refreshToken);
	}

	/**
	 * Logout: revoke the persisted login session represented by this JWT.
	 *
	 * @param token raw JWT, without the "Bearer " prefix
	 * @throws JwtException if the token is malformed, tampered with or expired
	 */
	public void logout(String token) {
		loginSessionService.revokeAccessToken(token);
	}

	/**
	 * Process forgot password request.
	 * @param phone
	 */
	public void forgotPassword(String phone) {
		requireActiveAccount(phone);
		String code = otpService.generate(phone);
		long minutes = Constant.OTP_EXPIRY_SECONDS / 60;
		smsSender.send(phone, "Mã xác thực của bạn là " + code
				+ ". Mã có hiệu lực " + minutes + " phút.");
	}

	/**
	 * Change password of patient.
	 * @param token
	 * @param req
	 */
	@Transactional
	public void changePassword(String token, ChangePasswordRequest req) {

		// Token must be valid and belong to a live persisted session.
		String phone = jwtService.extractUsername(token);
		assertActiveSession(token, phone);

		Account account = requireActiveAccount(phone);

		if (!passwordEncoder.matches(req.getOldPassword(), account.getEncodedPassword())) {
			throw new BadCredentialsException("Old password is incorrect");
		}

		if (req.getNewPassword().equals(req.getOldPassword())) {
			throw new InvalidFieldException("new_password", "New password must differ from the old password");
		}

		account.setEncodedPassword(passwordEncoder.encode(req.getNewPassword()));
		accountRepository.save(account);
		loginSessionService.revokeAllForUsername(phone, true);
	}

	@Transactional
	public void resetPassword(ResetPasswordRequest req) {

		String phone = req.getPhone();

		// 1. Account must exist
		Account account = accountRepository.findByUsername(phone)
				.orElseThrow(() ->
						new UsernameNotFoundException("Account not found"));

		// 2. Account must be active
		if (!Boolean.TRUE.equals(account.getActive())) {
			throw new DisabledException("Account is disabled");
		}

		// 3. Verify OTP and consume it
		if (!otpService.verifyAndConsume(phone, req.getOtp())) {
			throw new InvalidOtpException("OTP is invalid or expired");
		}

		// 4. Encode and save the new password
		account.setEncodedPassword(
				passwordEncoder.encode(req.getNewPassword())
		);

		accountRepository.save(account);

		// 5. Revoke every login session for this account.
		loginSessionService.revokeAllForUsername(phone, true);
	}


	@Transactional
	public CreateStaffResult createStaff(String token, CreateStaffRequest req) {

		// Verify caller
		String callerUsername = jwtService.extractUsername(token);
		assertActiveSession(token, callerUsername);
		Account caller = requireActiveAccount(callerUsername);

		if (!Roles.ADMIN.getName().equals(caller.getRole().getName())) {
			throw new AccessDeniedException("Access denied");
		}

		String phone = req.getPhone().trim();
		String fullName = req.getFullName().trim();

		// Validate role
		Role role = roleRepository.findById(req.getRoleId())
				.orElseThrow(() ->
						new EntityNotFoundException("Role not found"));

		if (Roles.ADMIN.getName().equals(role.getName())
				|| Roles.PATIENT.getName().equals(role.getName())) {
			throw new InvalidFieldException("role_id", "Role is not a staff role");
		}

		// Validate branch
		Branch branch = branchRepository.findById(req.getBranchId())
				.orElseThrow(() ->
						new EntityNotFoundException("Branch not found"));

		// Validate department
		Department department = departmentRepository.findById(req.getDepartmentId())
				.orElseThrow(() ->
						new EntityNotFoundException("Department not found"));

		if (!department.getBranchId().equals(branch.getId())) {
			throw new InvalidFieldException(
					"department_id",
					"Department does not belong to the branch"
			);
		}

		// Validate optional room
		if (req.getRoomId() != null) {
			Room room = roomRepository.findById(req.getRoomId())
					.orElseThrow(() ->
							new EntityNotFoundException("Room not found"));

			if (!room.getBranchId().equals(branch.getId())) {
				throw new InvalidFieldException(
						"room_id",
						"Room does not belong to the branch"
				);
			}
		}

		// Check phone availability
		if (accountRepository.existsByUsername(phone)) {
			throw new UserExistedException("Phone already registered");
		}

		// Gender: database values are the source of truth
		String gender = req.getGender();

		Sex sex = null;

		if (gender != null) {
			sex = switch (gender) {
				case "male" -> Sex.MALE;
				case "female" -> Sex.FEMALE;
				case "other" -> Sex.OTHER;
				default -> throw new InvalidFieldException(
						"gender",
						"Gender must be 'male', 'female' or 'other'"
				);
			};
		}

		// Create employee
		Employee employee = new Employee();
		employee.setFullName(fullName);
		employee.setPhone(phone);
		employee.setSex(sex == null ? null : sex.getDatabaseValue());
		employee.setBranch(branch);

		employee = employeeRepository.save(employee);

		// Create account
		Account account = new Account();
		account.setPersonId(employee.getId());
		account.setUsername(phone);
		account.setRole(role);
		account.setEncodedPassword(passwordEncoder.encode(req.getPassword()));
		account.setActive(true);

		try {
			accountRepository.saveAndFlush(account);
		} catch (DataIntegrityViolationException e) {
			String msg = NestedExceptionUtils.getMostSpecificCause(e).getMessage();

			if (msg != null && msg.contains("uq_tai_khoan_ten_dang_nhap")) {
				throw new UserExistedException("Phone already registered");
			}

			throw e;
		}

		return new CreateStaffResult(
				employee.getId(),
				employee.getFullName(),
				role.getId(),
				branch.getId(),
				department.getId()
		);
	}


	/**
	 * Check if account exists and is active
	 * @param phone
	 * @return
	 */
	private Account requireActiveAccount(String phone) {
		Account account = accountRepository.findByUsername(phone)
				.orElseThrow(() -> new UsernameNotFoundException("Account not found"));
		if (!Boolean.TRUE.equals(account.getActive())) {
			throw new DisabledException("Account is disabled");
		}
		return account;
	}

	private void assertActiveSession(String token, String username) {
		if (!loginSessionService.isActive(jwtService.extractSessionId(token), username)) {
			throw new JwtException("Token session has expired or been revoked");
		}
	}
}
