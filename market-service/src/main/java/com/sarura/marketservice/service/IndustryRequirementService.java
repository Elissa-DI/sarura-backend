package com.sarura.marketservice.service;

import com.sarura.marketservice.entities.IndustryRequirement;
import com.sarura.marketservice.requests.RegisterRequirementRequest;
import com.sarura.marketservice.requests.UpdateRequirementRequest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.UUID;

public interface IndustryRequirementService {
    IndustryRequirement registerRequirement(RegisterRequirementRequest registerRequirementRequest, String token);
    Page<IndustryRequirement> getRequirementsByOwnerId(Pageable pageable, UUID ownerId);
    IndustryRequirement editRequirement(UUID id, UpdateRequirementRequest updateRequest);
    void deleteRequirement(UUID id);
    IndustryRequirement getRequirementById(UUID id);
}
