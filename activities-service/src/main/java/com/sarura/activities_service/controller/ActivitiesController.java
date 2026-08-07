package com.sarura.activities_service.controller;


import com.sarura.activities_service.entities.Activity;
import com.sarura.activities_service.entities.domain.ApiResponse;
import com.sarura.activities_service.services.ActivitiesService;
import com.sarura.activities_service.utils.ActivityResponse;
import com.sarura.activities_service.utils.CreateActivityRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api/v1/activities")
public class ActivitiesController {
    private final ActivitiesService activitiesService;




    @PostMapping
    public ResponseEntity<ApiResponse<Activity>> setActivityForUser(
            @RequestBody CreateActivityRequest request,
            @RequestHeader("Authorization") String token
            ) {
        return new ApiResponse<>(HttpStatus.OK,activitiesService.setActivityForUser(request,token),"").toResponseEntity();
    }


    @GetMapping
    public ResponseEntity<ApiResponse<List<ActivityResponse>>> getActivities(
            @RequestHeader("Authorization") String token
    ){
        return  new ApiResponse<>(HttpStatus.OK,activitiesService.getActivities(token),"Activities retrieved successfully").toResponseEntity();
    }
}
