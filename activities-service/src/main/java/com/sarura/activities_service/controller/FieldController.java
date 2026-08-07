package com.sarura.activities_service.controller;

import com.sarura.activities_service.entities.domain.ApiResponse;
import com.sarura.activities_service.services.FieldService;
import com.sarura.activities_service.utils.CreateFieldRequest;
import com.sarura.activities_service.utils.FieldResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api/v1/activities/fields")
public class FieldController {

    private final FieldService fieldService;

    @PostMapping
    public ResponseEntity<ApiResponse<FieldResponse>> createField(
            @Valid @RequestBody CreateFieldRequest request,
            @RequestHeader("Authorization") String token
    ) {
        return new ApiResponse<>(HttpStatus.CREATED, fieldService.createField(request, token), "Field saved successfully")
                .toResponseEntity();
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<FieldResponse>>> getFields(
            @RequestHeader("Authorization") String token
    ) {
        return new ApiResponse<>(HttpStatus.OK, fieldService.getFields(token), "Fields retrieved successfully")
                .toResponseEntity();
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<FieldResponse>> getField(
            @PathVariable Integer id,
            @RequestHeader("Authorization") String token
    ) {
        return new ApiResponse<>(HttpStatus.OK, fieldService.getField(id, token), "Field retrieved successfully")
                .toResponseEntity();
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Object>> deleteField(
            @PathVariable Integer id,
            @RequestHeader("Authorization") String token
    ) {
        fieldService.deleteField(id, token);
        return new ApiResponse<>(HttpStatus.OK, null, "Field deleted successfully").toResponseEntity();
    }
}
