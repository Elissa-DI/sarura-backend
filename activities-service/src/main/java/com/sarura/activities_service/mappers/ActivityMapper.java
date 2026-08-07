package com.sarura.activities_service.mappers;


import com.sarura.activities_service.entities.Activity;
import com.sarura.activities_service.entities.ActivityStatus;
import com.sarura.activities_service.entities.domain.ApiResponse;
import com.sarura.activities_service.user.UserClient;
import com.sarura.activities_service.user.UserResponse;
import com.sarura.activities_service.utils.ActivityResponse;
import com.sarura.activities_service.utils.CreateActivityRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class ActivityMapper {

    public final UserClient userClient;

    public Activity toActivity(CreateActivityRequest createActivityRequest, String token) {
        if (createActivityRequest == null || token == null) {
            return null;
        }

        ApiResponse<UserResponse> authenticatedUser = userClient.getCurrentUser(token);


        return Activity
                .builder()
                .title(createActivityRequest.title())
                .description(createActivityRequest.description())
                .date(createActivityRequest.date())
                .ownerId(authenticatedUser.getData().getId())
                .status(createActivityRequest.status() != null ? createActivityRequest.status() : ActivityStatus.PENDING)

                .build();


    }

    public  ActivityResponse fromActivity(Activity activity) {

        return new ActivityResponse(
                activity.getId(),
                 activity.getOwnerId(),
                activity.getTitle(),
                activity.getDescription(),
                activity.getDate(),
                activity.getStatus()
        );

    }
}

