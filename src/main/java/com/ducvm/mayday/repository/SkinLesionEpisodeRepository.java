package com.ducvm.mayday.repository;

import com.ducvm.mayday.entity.ChronicMedicalRecord;
import com.ducvm.mayday.entity.SkinLesionEpisode;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface SkinLesionEpisodeRepository
		extends JpaRepository<SkinLesionEpisode, Long> {

	List<SkinLesionEpisode> findAllByPatient_IdOrderByCreatedAtDesc(
			Long patientId
	);

	List<SkinLesionEpisode> findAllByPatient_IdAndChronicMedicalRecord_IdOrderByCreatedAtDesc(
			Long patientId,
			Long medicalRecordId
	);

	Optional<SkinLesionEpisode> findByIdAndPatient_Id(
			Long id,
			Long patientId
	);

}
