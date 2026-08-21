package org.example.hackathon_de04.repository;

import org.example.hackathon_de04.model.entity.Pitch;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface PitchRepository extends JpaRepository<Pitch, Long> {

    List<Pitch> findByNameContainingIgnoreCase(String name);

    List<Pitch> findByPitchType_NameContainingIgnoreCase(String pitchTypeName);

}
