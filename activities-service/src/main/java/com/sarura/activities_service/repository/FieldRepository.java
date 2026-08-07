package com.sarura.activities_service.repository;

import com.sarura.activities_service.entities.Field;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface FieldRepository extends JpaRepository<Field, Integer> {

    List<Field> findByOwnerId(UUID ownerId);
}
