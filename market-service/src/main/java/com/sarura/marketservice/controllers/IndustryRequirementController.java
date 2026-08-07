package com.sarura.marketservice.controllers;

import com.sarura.marketservice.domains.ApiResponse;
import com.sarura.marketservice.entities.IndustryRequirement;
import com.sarura.marketservice.requests.RegisterRequirementRequest;
import com.sarura.marketservice.requests.UpdateRequirementRequest;
import com.sarura.marketservice.service.IndustryRequirementService;
import com.sarura.marketservice.service.impls.IndustryRequirementServiceImpl;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/requirements")
@RequiredArgsConstructor
public class IndustryRequirementController {
    private final IndustryRequirementServiceImpl industryRequirementService;

    @PostMapping
    public ResponseEntity<ApiResponse<IndustryRequirement>> create(
           @RequestBody RegisterRequirementRequest registerRequirementRequest,
           @RequestHeader("Authorization") String authHeader
           ) {
        IndustryRequirement industryRequirement = this.industryRequirementService.registerRequirement(registerRequirementRequest,authHeader);
        return new ApiResponse<>(HttpStatus.CREATED,"Requirement added successfully",industryRequirement).toResponseEntity();


    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<IndustryRequirement>> editRequirement(
            @RequestBody UpdateRequirementRequest updateRequirementRequest,
            @PathVariable UUID  id
    ) {
        IndustryRequirement industryRequirement = this.industryRequirementService.editRequirement(id,updateRequirementRequest);
        return new ApiResponse<>(HttpStatus.CREATED,"Requirement updated successfully",industryRequirement).toResponseEntity();

    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<IndustryRequirement>> getRequirement(
            @PathVariable UUID  id
    ) {
        IndustryRequirement industryRequirement = this.industryRequirementService.getRequirementById(id);
        return new ApiResponse<>(HttpStatus.OK,"Requirement retrieved successfully",industryRequirement).toResponseEntity();
    }

    @GetMapping("/owner/{id}")
    public ResponseEntity<ApiResponse<Page<IndustryRequirement>>> getRequirementByOwner(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @PathVariable UUID  id
    ) {
        Pageable pageable = PageRequest.of(page,size);
        Page<IndustryRequirement> industryRequirements = this.industryRequirementService.getRequirementsByOwnerId(pageable,id);
        return new ApiResponse<>(HttpStatus.OK,"Requirements retrieved successfully",industryRequirements).toResponseEntity();

    }

}
