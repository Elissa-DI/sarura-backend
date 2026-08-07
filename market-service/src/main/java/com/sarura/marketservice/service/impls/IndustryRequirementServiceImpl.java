package com.sarura.marketservice.service.impls;

import com.sarura.marketservice.client.UserClient;
import com.sarura.marketservice.entities.IndustryRequirement;
import com.sarura.marketservice.repositories.IndustryRequirementRepository;
import com.sarura.marketservice.requests.RegisterRequirementRequest;
import com.sarura.marketservice.requests.UpdateRequirementRequest;
import com.sarura.marketservice.service.IndustryRequirementService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class IndustryRequirementServiceImpl implements IndustryRequirementService {

    private final IndustryRequirementRepository requirementRepository;
    private final UserClient userClient;

    @Override
    @Transactional
    public IndustryRequirement registerRequirement(RegisterRequirementRequest registerRequirementRequest, String token) {
        // Get current user ID from auth service
        UUID currentUserId = userClient.getCurrentUserId(token);

        IndustryRequirement requirement = IndustryRequirement.builder()
                .productName(registerRequirementRequest.getProduct())
                .quantity(registerRequirementRequest.getAmount())
                .industryId(currentUserId)
                .build();

        return requirementRepository.save(requirement);
    }

    @Override
    public Page<IndustryRequirement> getRequirementsByOwnerId(Pageable pageable, UUID ownerId) {
        return requirementRepository.findByIndustryId(ownerId, pageable);
    }

    @Override
    @Transactional
    public IndustryRequirement editRequirement(UUID id, UpdateRequirementRequest updateRequest) {
        IndustryRequirement requirement = requirementRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Requirement not found with id: " + id));

        requirement.setQuantity(updateRequest.getAmount());

        return requirementRepository.save(requirement);
    }

    @Override
    @Transactional
    public void deleteRequirement(UUID id) {
        IndustryRequirement requirement = requirementRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Requirement not found with id: " + id));

        requirementRepository.delete(requirement);
    }

    @Override
    public IndustryRequirement getRequirementById(UUID id) {
        return requirementRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Requirement not found with id: " + id));
    }
}