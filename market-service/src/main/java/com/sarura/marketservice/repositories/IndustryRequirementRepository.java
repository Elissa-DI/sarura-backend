package com.sarura.marketservice.repositories;

import com.sarura.marketservice.entities.IndustryRequirement;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.UUID;

@Repository
public interface IndustryRequirementRepository extends JpaRepository<IndustryRequirement,UUID> {
    Page<IndustryRequirement> findByIndustryId(UUID ownerId, Pageable pageable);
}
