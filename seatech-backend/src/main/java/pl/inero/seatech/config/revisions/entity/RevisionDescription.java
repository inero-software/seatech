package pl.inero.seatech.config.revisions.entity;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.envers.RevisionEntity;
import org.hibernate.envers.RevisionNumber;
import org.hibernate.envers.RevisionTimestamp;
import pl.inero.seatech.config.revisions.RevisionDescriptionListener;

@Entity
@RevisionEntity(RevisionDescriptionListener.class)
@Getter
@Setter
@NoArgsConstructor
@Table(name = "revinfo")
@EqualsAndHashCode(of = {"rev", "revtstmp"})
public class RevisionDescription {
    @Id
    @GeneratedValue
    @RevisionNumber
    private int rev;

    @RevisionTimestamp
    private long revtstmp;

    private String userId;
}
