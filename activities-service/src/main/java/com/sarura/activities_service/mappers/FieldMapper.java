package com.sarura.activities_service.mappers;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sarura.activities_service.entities.Field;
import com.sarura.activities_service.exceptions.BadRequestException;
import com.sarura.activities_service.utils.CreateFieldRequest;
import com.sarura.activities_service.utils.FieldResponse;
import com.sarura.activities_service.utils.GeoPoint;
import com.sarura.activities_service.utils.GeoUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class FieldMapper {

    private final ObjectMapper objectMapper;

    public Field toField(CreateFieldRequest request, UUID ownerId) {
        return Field.builder()
                .name(request.name())
                .ownerId(ownerId)
                .boundary(writeBoundary(request.boundary()))
                .areaHectares(GeoUtils.calculateAreaHectares(request.boundary()))
                .createdAt(LocalDateTime.now())
                .build();
    }

    public FieldResponse fromField(Field field) {
        return new FieldResponse(
                field.getId(),
                field.getOwnerId(),
                field.getName(),
                readBoundary(field.getBoundary()),
                field.getAreaHectares(),
                field.getCreatedAt()
        );
    }

    private String writeBoundary(List<GeoPoint> boundary) {
        try {
            return objectMapper.writeValueAsString(boundary);
        } catch (JsonProcessingException e) {
            throw new BadRequestException("Invalid boundary points");
        }
    }

    private List<GeoPoint> readBoundary(String boundary) {
        try {
            return objectMapper.readValue(boundary, new TypeReference<List<GeoPoint>>() {
            });
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Corrupt boundary data for field", e);
        }
    }
}
