package com.ducvm.mayday.repository;

import com.ducvm.mayday.entity.SkinLesionPhoto;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SkinLesionPhotoRepository extends JpaRepository<SkinLesionPhoto, Long> {

	void deleteAllBySkinLesionEpisode_Id(Long episodeId);

	@Modifying
	@Query("""
    UPDATE SkinLesionPhoto p
    SET p.lesionLocation = null
    WHERE p.lesionLocation.id = :locationId
""")
	int detachPhotosFromLocation(@Param("locationId") Long locationId);

	List<SkinLesionPhoto> findAllByLesionLocation_IdOrderByCapturedAtDesc(
			Long locationId
	);

	Optional<SkinLesionPhoto>
	findByIdAndSkinLesionEpisode_Patient_Id(
			Long id,
			Long patientId
	);

}
