package pl.inero.seatech.notifications.control.repositories;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.inero.seatech.notifications.entity.Notification;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Integer> {
    List<Notification> findAllByUserIdAndUnreadOrderByCreatedAtDesc(String userId, boolean unread);
}
