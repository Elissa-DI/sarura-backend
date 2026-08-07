package com.sarura.activities_service.entities;


import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.UUID;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Entity
@Builder
@Table(name = "field")
public class Field {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer id;
    private UUID ownerId;
    private String name;

    // Boundary points serialized as a GeoJSON-shaped JSON string ([{lat,lng}, ...]) rather
    // than a native geometry column - no PostGIS dependency for a Tier-1 polygon this small.
    @Column(columnDefinition = "TEXT", nullable = false)
    private String boundary;

    private Double areaHectares;
    private LocalDateTime createdAt;
}
