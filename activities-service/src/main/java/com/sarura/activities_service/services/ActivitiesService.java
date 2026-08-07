package com.sarura.activities_service.services;


import com.sarura.activities_service.entities.Activity;
import com.sarura.activities_service.mappers.ActivityMapper;
import com.sarura.activities_service.repository.ActivitiesRepository;
import com.sarura.activities_service.user.UserClient;
import com.sarura.activities_service.user.UserResponse;
import com.sarura.activities_service.utils.ActivityResponse;
import com.sarura.activities_service.utils.CreateActivityRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ActivitiesService {

    private final ActivitiesRepository activitiesRepository;
    private final ActivityMapper activityMapper;
    private final UserClient userClient;

    public Activity setActivityForUser(CreateActivityRequest request, String token){
        return activitiesRepository.save(activityMapper.toActivity(request,token));
    }


    /*
    It gets the list of activities for a currently authenticated user
     */
    public List<ActivityResponse> getActivities(String token){
        UserResponse authenticatedUser= userClient.getCurrentUser(token).getData();
        System.out.println(authenticatedUser.getId());

        return  activitiesRepository
                .findByOwnerId(authenticatedUser.getId())
                .stream()
                .map(activityMapper::fromActivity)
                .collect(Collectors.toList());
    }
}
