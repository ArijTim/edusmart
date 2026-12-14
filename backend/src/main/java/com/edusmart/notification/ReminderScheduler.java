package com.edusmart.notification;

import com.edusmart.enrollment.Enrollment;
import com.edusmart.enrollment.EnrollmentRepository;
import com.edusmart.user.SettingsService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;

/** Daily reminder for students inactive in a course — at most one per inactivity period. */
@Component
@RequiredArgsConstructor
public class ReminderScheduler {
    private static final Logger log = LoggerFactory.getLogger(ReminderScheduler.class);
    private final EnrollmentRepository enrollments;
    private final NotificationService notifications;
    private final SettingsService settings;

    @Scheduled(cron = "${app.reminders.cron:0 0 8 * * *}")
    @Transactional
    public int sendReminders() {
        int days = settings.reminderDays();
        Instant now = Instant.now();
        int sent = 0;
        for (Enrollment e : enrollments.findDueForReminder(now.minus(Duration.ofDays(days)))) {
            long idle = Duration.between(e.getLastActivityAt(), now).toDays();
            notifications.notify(e.getStudent().getId(), NotificationType.REMINDER, "Time to get back to learning",
                    "You have not studied " + e.getCourse().getTitle() + " for " + idle + " days.",
                    "/learn/courses/" + e.getCourse().getId());
            e.setLastReminderAt(now);
            sent++;
        }
        if (sent > 0) log.info("Sent {} inactivity reminder(s)", sent);
        return sent;
    }
}
