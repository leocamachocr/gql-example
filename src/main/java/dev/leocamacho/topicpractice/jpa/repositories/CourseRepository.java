package dev.leocamacho.topicpractice.jpa.repositories;

import dev.leocamacho.topicpractice.jpa.entities.CourseEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface CourseRepository extends JpaRepository<CourseEntity, UUID> {

    boolean existsByName(String name);

    List<CourseEntity> findByNameContainingIgnoreCaseOrDescriptionContainingIgnoreCase(
            String nameTerm, String descriptionTerm);
}
