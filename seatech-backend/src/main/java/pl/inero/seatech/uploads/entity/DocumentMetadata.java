package pl.inero.seatech.uploads.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.*;
import org.hibernate.envers.Audited;
import pl.inero.seatech.noa.entity.Noa;

import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@EqualsAndHashCode(of = "bid")
@NoArgsConstructor
@Getter
@Setter
@Audited
@AllArgsConstructor
public class DocumentMetadata {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @Setter(AccessLevel.NONE)
    private final UUID bid = UUID.randomUUID();

    @NotNull
    private LocalDateTime uploadAt;

    @NotNull
    @Column(columnDefinition = "bpchar")
    private String uploader;

    @NotNull
    @Column(columnDefinition = "bpchar")
    private String bucketKey;

    @NotNull
    @Column(columnDefinition = "bpchar")
    private String description;

    @NotNull
    @Column(columnDefinition = "bpchar")
    private String originalFilename;

    @NotNull
    private long size;

    @ManyToOne
    @JoinColumn(name = "noa_id")
    private Noa noa;
}
