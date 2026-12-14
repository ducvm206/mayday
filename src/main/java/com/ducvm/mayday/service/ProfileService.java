package com.ducvm.mayday.service;

import com.ducvm.mayday.dataset.GetProfileResult;
import com.ducvm.mayday.dataset.UpdateProfileRequest;
import com.ducvm.mayday.entity.Account;
import com.ducvm.mayday.entity.Patient;
import com.ducvm.mayday.entity.Person;
import com.ducvm.mayday.repository.AccountRepository;
import com.ducvm.mayday.repository.MedicalRecordRepository;
import com.ducvm.mayday.repository.PatientRepository;
import com.ducvm.mayday.repository.PersonRepository;
import com.ducvm.mayday.security.JwtService;
import com.ducvm.mayday.enums.Sex;
import com.ducvm.mayday.util.Constant;
import jakarta.persistence.EntityNotFoundException;
import jakarta.transaction.Transactional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneId;

@Service
public class ProfileService {

	@Autowired
	private AccountRepository accountRepository;

	@Autowired
	private PersonRepository personRepository;

	@Autowired
	private MedicalRecordRepository medicalRecordRepository;

	@Autowired
	private JwtService jwtService;

	@Autowired
	private LoginSessionService loginSessionService;

	public GetProfileResult getProfile(String token) {
		String phone = jwtService.extractUsername(token);
		assertActiveSession(token, phone);
		Account account = requireActiveAccount(phone);

		Person person = personRepository.findById(account.getPersonId())
				.orElseThrow(() -> new EntityNotFoundException("Person not found"));

		Patient patient = person instanceof Patient p ? p : null;

		LocalDate firstVisit = null;

		if (patient != null) {
			firstVisit = medicalRecordRepository
				.findFirstByPatientIdAndFirstVisitTimeIsNotNullAndStatusNotOrderByFirstVisitTimeAsc(
					patient.getId(), "cancelled"
				)
				.map(record -> record.getFirstVisitTime()
					.atZone(ZoneId.of("Asia/Ho_Chi_Minh"))
					.toLocalDate())
				.orElse(null);
			if (firstVisit == null && person.getCreatedAt() != null) {
				firstVisit = person.getCreatedAt().atZone(ZoneId.of("Asia/Ho_Chi_Minh")).toLocalDate();
			}
		}

		return new GetProfileResult(
				person.getId(),
				person.getFullName(),
				person.getPhone(),
				account.getRole().getId(),
				Sex.fromValue(person.getSex()).map(Sex::getApiValue).orElse(person.getSex()),
				person.getDateOfBirth() != null
						? person.getDateOfBirth().getYear()
						: null,

				patient != null ? patient.getOccupation() : null,
				patient != null ? patient.getEthnicity() : null,

				person.getAddress(),
				person.getWard(),
				person.getCity(),

				patient != null ? patient.getMedicalInsuranceNumber() : null,
				patient != null && patient.getMedicalInsuranceExpiry() != null
						? patient.getMedicalInsuranceExpiry().toString()
						: null,

				patient != null ? extractFamilyName(patient.getFamilyNameAndAddress()) : null,
				patient != null ? patient.getFamilyPhoneNumber() : null,

				firstVisit,
				null
		);
	}

	@Transactional
	public GetProfileResult updateProfile(String token, UpdateProfileRequest req) {
		validateProfileRequest(req);
		String phone = jwtService.extractUsername(token);
		assertActiveSession(token, phone);
		Account account = requireActiveAccount(phone);

		Person person = personRepository.findById(account.getPersonId())
				.orElseThrow(() -> new EntityNotFoundException("Person not found"));

		if (req.fullName() != null) {
			person.setFullName(req.fullName().trim());
		}

		if (req.gender() != null) {
			person.setSex(Sex.fromValue(req.gender()).orElseThrow().getDatabaseValue());
		}

		if (req.dateOfBirth() != null) {
			person.setDateOfBirth(LocalDate.parse(req.dateOfBirth()));
		}

		if (req.hamletAddress() != null) {
			person.setAddress(req.hamletAddress());
		}

		if (req.communeAddress() != null) {
			person.setWard(req.communeAddress());
		}

		if (req.cityAddress() != null) {
			person.setCity(req.cityAddress());
		}
		if (req.yearOfBirth() != null) {
			LocalDate previous = person.getDateOfBirth();
			person.setDateOfBirth(LocalDate.of(req.yearOfBirth(),
					previous == null ? 1 : previous.getMonthValue(),
					previous == null ? 1 : Math.min(previous.getDayOfMonth(),
							LocalDate.of(req.yearOfBirth(), previous.getMonthValue(), 1).lengthOfMonth())));
		}

		if (person instanceof Patient patient) {
			if (req.careerPresent()) {
				patient.setOccupation(req.career());
			}

			if (req.ethnic() != null) {
				patient.setEthnicity(req.ethnic());
			}

			if (req.healthInsuranceNumber() != null) {
				patient.setMedicalInsuranceNumber(req.healthInsuranceNumber());
			}

			if (req.healthInsuranceValidate() != null) {
				patient.setMedicalInsuranceExpiry(
						LocalDate.parse(req.healthInsuranceValidate())
				);
			}

			if (req.nextOfKinPhone() != null) {
				patient.setFamilyPhoneNumber(req.nextOfKinPhone());
			}
			if (req.nextOfKinNamePresent()) {
				patient.setFamilyNameAndAddress(req.nextOfKinName());
			}
		}

		GetProfileResult updated = getProfile(token);
		return new GetProfileResult(updated.userId(), updated.fullName(), updated.phone(), updated.roleId(),
				Sex.fromValue(updated.gender()).map(Sex::getApiValue).orElse(updated.gender()),
				updated.yearOfBirth(), updated.career(), updated.ethnic(), updated.address(), updated.ward(),
				updated.city(), updated.healthInsuranceNumber(), updated.healthInsuranceValidate(),
				req.nextOfKinNamePresent() ? req.nextOfKinName() : updated.nextOfKinName(),
				updated.nextOfKinPhone(), updated.firstVisit(),
				req.workPlacePresent() ? req.workPlace() : updated.workPlace());
	}

	private void assertActiveSession(String token, String username) {
		if (!loginSessionService.isActive(jwtService.extractSessionId(token), username)) {
			throw new JwtException("Token session has expired or been revoked");
		}
	}

	private void validateProfileRequest(UpdateProfileRequest req) {
		checkLength(req.fullName(), 100);
		checkLength(req.gender(), 255);
		checkLength(req.career(), 255);
		checkLength(req.ethnic(), 255);
		checkLength(req.hamletAddress(), 255);
		checkLength(req.communeAddress(), 255);
		checkLength(req.cityAddress(), 255);
		checkLength(req.workPlace(), 255);
		checkLength(req.healthInsuranceNumber(), 255);
		checkLength(req.nextOfKinName(), 255);
		checkLength(req.nextOfKinPhone(), 255);
		if (req.fullName() != null && req.fullName().isBlank()) throw new IllegalArgumentException("Full name cannot be blank");
		if (req.gender() != null && !java.util.Set.of("male", "female", "other").contains(req.gender())) throw new IllegalArgumentException("Invalid gender");
		if (req.yearOfBirth() != null && (req.yearOfBirth() < 1900 || req.yearOfBirth() > LocalDate.now().getYear())) throw new IllegalArgumentException("Invalid year of birth");
		if (req.healthInsuranceValidate() != null) LocalDate.parse(req.healthInsuranceValidate());
		if (req.dateOfBirth() != null) LocalDate.parse(req.dateOfBirth());
		if (req.nextOfKinPhone() != null && !req.nextOfKinPhone().matches(Constant.PHONE_NUMBER_REGEX)) throw new IllegalArgumentException("Invalid next of kin phone");
		for (String value : new String[]{req.fullName(), req.gender(), req.career(), req.ethnic(), req.hamletAddress(), req.communeAddress(), req.cityAddress(), req.workPlace(), req.healthInsuranceNumber(), req.nextOfKinName()}) {
			if (value != null && value.toLowerCase().contains("<script")) throw new IllegalArgumentException("Unsafe profile value");
		}
	}

	private void checkLength(String value, int max) {
		if (value != null && value.length() > max) throw new IllegalArgumentException("Profile field is too long");
	}

	private Account requireActiveAccount(String phone) {
		Account account = accountRepository.findByUsername(phone)
				.orElseThrow(() -> new UsernameNotFoundException("Account not found"));

		if (!Boolean.TRUE.equals(account.getActive())) {
			throw new DisabledException("Account is disabled");
		}

		return account;
	}

	private String extractFamilyName(String familyNameAndAddress) {
		// The current schema stores this value as one combined text field.
		return familyNameAndAddress;
	}
}
