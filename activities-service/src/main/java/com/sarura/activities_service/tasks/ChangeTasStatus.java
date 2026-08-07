package com.sarura.activities_service.tasks;


import com.sarura.activities_service.entities.Activity;
import com.sarura.activities_service.entities.ActivityStatus;
import com.sarura.activities_service.repository.ActivitiesRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Slf4j
@Component
@RequiredArgsConstructor
public class ChangeTasStatus {

   private final ActivitiesRepository activitiesRepository;

//   Changing the status to completed of the activity if the current date is after activity's date
    @Scheduled(cron = "0 0 0 * * * ")
    public void changeTasStatus() {
        log.info("Updating the status of the activities");

        LocalDate currentDate = LocalDate.now();
        List<Activity> pendingActivities = activitiesRepository.findByStatus(ActivityStatus.PENDING);

        for (Activity activity: pendingActivities){
            if (activity.getDate().isBefore(currentDate)){
                activity.setStatus(ActivityStatus.COMPLETED);
                activitiesRepository.save(activity);
            }
        }
    }
}
