package pl.inero.seatech.notifications.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.Audited;
import pl.inero.seatech.commons.utils.SafeAccess;
import pl.inero.seatech.noa.boundary.controllers.dto.NoaStatusUpdate;
import pl.inero.seatech.noa.entity.Noa;
import pl.inero.seatech.noa.entity.NoaState;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@Audited
@AllArgsConstructor
@NoArgsConstructor
public class Notification {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;
    private String userId;
    private String message;
    @ManyToOne
    @JoinColumn(name = "noa_id", referencedColumnName = "id")
    private Noa noa;
    private LocalDateTime createdAt = LocalDateTime.now();
    private boolean unread = true;
    @Enumerated(EnumType.STRING)
    private NoaState state;

    public static Notification fromNoaStatusUpdate(NoaStatusUpdate noaStatusUpdate, Noa noa, String userId) {
        Notification notification = new Notification();
        notification.setMessage(noaStatusUpdate.message());
        notification.setUserId(userId);
        notification.setNoa(noa);
        notification.setCreatedAt(LocalDateTime.now());
        notification.setState(noaStatusUpdate.state());
        notification.setUnread(true);
        return notification;
    }
}
