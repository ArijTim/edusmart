package com.edusmart.notification;

import com.edusmart.common.Exceptions.NotFoundException;
import com.edusmart.common.PageRequests;
import com.edusmart.common.PageResponse;
import com.edusmart.user.User;
import com.edusmart.user.UserRepository;
import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

/**
 * In-app notifications. {@link #notify} joins the caller's transaction, so a notification exists
 * only if the business operation that caused it committed.
 */
@Service
@RequiredArgsConstructor
public class NotificationService {
    private final NotificationRepository repo;
    private final EntityManager em;

    public record NotificationDto(Long id, NotificationType type, String title, String message, String link,
                                  boolean read, Instant createdAt) {
        static NotificationDto from(Notification n) {
            return new NotificationDto(n.getId(), n.getType(), n.getTitle(), n.getMessage(), n.getLink(),
                    n.getReadAt() != null, n.getCreatedAt());
        }
    }

    @Transactional
    public void notify(Long userId, NotificationType type, String title, String message, String link) {
        Notification n = new Notification();
        n.setUser(em.getReference(User.class, userId));   // no SELECT needed for the FK
        n.setType(type);
        n.setTitle(truncate(title, 200));
        n.setMessage(truncate(message, 1000));
        n.setLink(link);
        repo.save(n);
    }

    @Transactional(readOnly = true)
    public PageResponse<NotificationDto> list(Long userId, boolean unreadOnly, int page, int size) {
        var pageable = PageRequests.of(page, size, Sort.unsorted());
        var result = unreadOnly
                ? repo.findByUserIdAndReadAtIsNullOrderByCreatedAtDesc(userId, pageable)
                : repo.findByUserIdOrderByCreatedAtDesc(userId, pageable);
        return PageResponse.of(result, NotificationDto::from);
    }

    @Transactional(readOnly = true)
    public long unreadCount(Long userId) {
        return repo.countByUserIdAndReadAtIsNull(userId);
    }

    @Transactional
    public NotificationDto markRead(Long id, Long userId) {
        Notification n = repo.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new NotFoundException("Notification not found"));
        if (n.getReadAt() == null) {
            n.setReadAt(Instant.now());
        }
        return NotificationDto.from(n);
    }

    @Transactional
    public int markAllRead(Long userId) {
        return repo.markAllRead(userId, Instant.now());
    }

    private static String truncate(String s, int max) {
        return s.length() <= max ? s : s.substring(0, max - 1) + "…";
    }
}
