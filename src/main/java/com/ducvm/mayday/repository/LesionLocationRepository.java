package com.ducvm.mayday.repository;

import com.ducvm.mayday.entity.LesionLocation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface LesionLocationRepository extends JpaRepository<LesionLocation, Long> {

	void deleteAllBySkinLesionEpisode_Id(Long episodeId);

	List<LesionLocation> findAllBySkinLesionEpisode_IdOrderByCreatedAtDesc(
			Long episodeId
	);

	Optional<LesionLocation> findByIdAndSkinLesionEpisode_Patient_Id(Long id, Long patientId);

	Optional<LesionLocation>
	findByIdAndSkinLesionEpisode_IdAndSkinLesionEpisode_Patient_Id(
			Long id,
			Long episodeId,
			Long patientId
	);

}
