package com.sarura.activities_service.repository;

import com.sarura.activities_service.entities.Activity;
import com.sarura.activities_service.entities.ActivityStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ActivitiesRepository extends JpaRepository<Activity, Integer> {

    List<Activity> findByOwnerId(UUID ownerId);

    List<Activity> findByStatus(ActivityStatus status);
}
