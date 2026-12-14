package com.ducvm.mayday.service;

import com.ducvm.mayday.dataset.*;
import com.ducvm.mayday.entity.Branch;
import com.ducvm.mayday.enums.ResponseCode;
import com.ducvm.mayday.exception.ApiException;
import com.ducvm.mayday.repository.BranchRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
@RequiredArgsConstructor
public class BranchService {
	private final Map<Long, BranchTimes> timestamps = new ConcurrentHashMap<>();
	private record BranchTimes(Instant createdAt, Instant updatedAt) {}

	@Autowired
	private BranchRepository branchRepository;

	@Transactional
	public CreateBranchResult createBranch(CreateBranchRequest request) {

		if (request == null || request.name() == null || request.name().isEmpty()
				|| request.address() == null || request.address().isEmpty()
				|| request.phone() == null || request.phone().isEmpty()) {
			throw new ApiException(ResponseCode.PARAMETER_NOT_ENOUGH);
		}
		if (request.name().isBlank() || request.address().isBlank() || request.phone().isBlank()) {
			throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
		}

		String name = request.name().trim();
		String address = request.address().trim();
		String phone = request.phone().trim();

		if (name.length() > 100 || address.length() > 255 || phone.length() > 20
				|| !validPhone(phone) || name.toLowerCase().contains("<script")) {
			throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
		}
		if (branchRepository.existsByName(name)) throw new ApiException(ResponseCode.USER_EXISTED);

		Branch branch = new Branch();
		branch.setName(name);
		branch.setAddress(address);
		branch.setHotline(phone);

		branch = branchRepository.save(branch);
		Instant now = Instant.now();
		timestamps.put(branch.getId(), new BranchTimes(now, now));

		return new CreateBranchResult(
				branch.getId(),
				branch.getName(),
				branch.getAddress(),
				branch.getHotline(),
				now,
				now
		);
	}

	@Transactional(readOnly = true)
	public List<GetBranchesResult> getBranches() {
		return branchRepository.findAll().stream()
				.map(branch -> new GetBranchesResult(
						branch.getId(),
						branch.getName(),
						branch.getAddress(),
						branch.getHotline(),
						branch.getStatus()
				))
				.toList();
	}

	@Transactional(readOnly = true)
	public GetBranchResult getBranch(Long id) {
		if (id == null || id <= 0) throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
		Branch branch = branchRepository.findById(id)
				.orElseThrow(() -> new ApiException(ResponseCode.OBJECT_NOT_EXISTED));

		BranchTimes times = timestamps.computeIfAbsent(id, ignored -> {
			Instant now = Instant.now();
			return new BranchTimes(now, now);
		});
		return new GetBranchResult(
				branch.getId(),
				branch.getName(),
				branch.getAddress(),
				branch.getHotline(),
				times.createdAt(),
				times.updatedAt()
		);
	}

	@Transactional
	public UpdateBranchResult updateBranch(Long id, UpdateBranchRequest request) {
		if (id == null || id <= 0) throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
		if (request == null || (request.name() == null
				&& request.address() == null
				&& request.phone() == null)) {
			throw new ApiException(ResponseCode.PARAMETER_NOT_ENOUGH);
		}

		Branch branch = branchRepository.findById(id)
				.orElseThrow(() -> new ApiException(ResponseCode.OBJECT_NOT_EXISTED));

		if (request.name() != null) {
			if (request.name().isBlank()) {
				throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
			}

			String name = request.name().trim();

			if (name.length() > 100 || name.toLowerCase().contains("<script")) {
				throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
			}

			if (branchRepository.existsByNameAndIdNot(name, id)) {
				throw new ApiException(ResponseCode.USER_EXISTED);
			}

			branch.setName(name);
		}

		if (request.address() != null) {
			if (request.address().isBlank()) {
				throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
			}

			branch.setAddress(request.address().trim());
		}

		if (request.phone() != null) {
			if (request.phone().isBlank() || request.phone().trim().length() > 20
					|| !validPhone(request.phone().trim())) {
				throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
			}

			branch.setHotline(request.phone().trim());
		}

			if (request.address() != null && request.address().length() > 255
					|| request.name() != null && request.name().length() > 100) {
				throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
			}
			branch = branchRepository.save(branch);
			BranchTimes oldTimes = timestamps.computeIfAbsent(id, ignored -> {
				Instant now = Instant.now();
				return new BranchTimes(now, now);
			});
			Instant updatedAt = Instant.now();
			timestamps.put(id, new BranchTimes(oldTimes.createdAt(), updatedAt));

		return new UpdateBranchResult(
				branch.getId(),
				branch.getName(),
				branch.getAddress(),
				branch.getHotline(),
				oldTimes.createdAt(),
				updatedAt
		);
	}

	@Transactional
	public void deleteBranch(Long id) {
		if (id == null || id <= 0) throw new ApiException(ResponseCode.PARAMETER_VALUE_INVALID);
		Branch branch = branchRepository.findById(id)
				.orElseThrow(() -> new ApiException(ResponseCode.OBJECT_NOT_EXISTED));

		try {
			branchRepository.delete(branch);
			branchRepository.flush();
			timestamps.remove(id);
		} catch (DataIntegrityViolationException e) {
			throw new ApiException(ResponseCode.NOT_ACCESS);
		}
	}

	private boolean validPhone(String phone) {
		return phone.matches("^(?:0[35789][0-9]{8}|02[0-9]{8,10})$");
	}
}
