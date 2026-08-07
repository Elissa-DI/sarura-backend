package com.sarura.activities_service.services;

import com.sarura.activities_service.entities.Field;
import com.sarura.activities_service.exceptions.FieldNotFoundException;
import com.sarura.activities_service.mappers.FieldMapper;
import com.sarura.activities_service.repository.FieldRepository;
import com.sarura.activities_service.user.UserClient;
import com.sarura.activities_service.utils.CreateFieldRequest;
import com.sarura.activities_service.utils.FieldResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FieldService {

    private final FieldRepository fieldRepository;
    private final FieldMapper fieldMapper;
    private final UserClient userClient;

    public FieldResponse createField(CreateFieldRequest request, String token) {
        UUID ownerId = userClient.getCurrentUser(token).getData().getId();
        Field saved = fieldRepository.save(fieldMapper.toField(request, ownerId));
        return fieldMapper.fromField(saved);
    }

    public List<FieldResponse> getFields(String token) {
        UUID ownerId = userClient.getCurrentUser(token).getData().getId();
        return fieldRepository.findByOwnerId(ownerId)
                .stream()
                .map(fieldMapper::fromField)
                .collect(Collectors.toList());
    }

    public FieldResponse getField(Integer id, String token) {
        Field field = ownedField(id, token);
        return fieldMapper.fromField(field);
    }

    public void deleteField(Integer id, String token) {
        Field field = ownedField(id, token);
        fieldRepository.delete(field);
    }

    private Field ownedField(Integer id, String token) {
        UUID ownerId = userClient.getCurrentUser(token).getData().getId();
        Field field = fieldRepository.findById(id)
                .orElseThrow(() -> new FieldNotFoundException("Field not found"));

        // Same "not found" for wrong-owner as for missing - don't leak whether a given
        // field id belongs to someone else.
        if (!field.getOwnerId().equals(ownerId)) {
            throw new FieldNotFoundException("Field not found");
        }
        return field;
    }
}
