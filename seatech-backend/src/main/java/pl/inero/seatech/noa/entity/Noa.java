package pl.inero.seatech.noa.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.envers.AuditJoinTable;
import org.hibernate.envers.Audited;
import pl.inero.seatech.commons.utils.SafeAccess;
import pl.inero.seatech.auth.entity.UserData;
import pl.inero.seatech.company.entity.Company;
import pl.inero.seatech.uploads.entity.DocumentMetadata;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

// NOTE: Hibernate interprets char(n) as bpchar

@Entity
@EqualsAndHashCode(of = "bid")
@NoArgsConstructor
@Getter
@Setter
@Audited
@AllArgsConstructor
public class Noa {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @Setter(AccessLevel.NONE)
    private UUID bid = UUID.randomUUID();

    /**
     * format: "YYYY/num1" - num1 is the number of NoA this year, starting from 1, for example: 2025/42
     */
    @Column(columnDefinition = "bpchar")
    private String berthNumber;

    @ManyToOne
    @JoinColumn(name = "ship_id")
    private Ship ship;

    private LocalDateTime sentAt;
    private LocalDateTime updatedAt;

    @OneToMany(mappedBy = "noa", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.EAGER)
    @AuditJoinTable(name = "entry_aud")
    private List<Entry> entries = new ArrayList<>();

    @OneToOne(cascade = CascadeType.ALL, orphanRemoval = true)
    @JoinColumn(name = "current_entry_id")
    private Entry currentEntry;

    private boolean multipleEntry = false;

    @OneToMany(mappedBy = "noa", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<DocumentMetadata> documents;

    public LocalDateTime getEta() {
        return SafeAccess.getOrNull(currentEntry, Entry::getEta);
    }

    public void setEta(LocalDateTime eta) {
        if (currentEntry != null) {
            currentEntry.setEta(eta);
        }
    }

    public LocalDateTime getEtd() {
        return SafeAccess.getOrNull(currentEntry, Entry::getEtd);
    }

    public void setEtd(LocalDateTime etd) {
        if (currentEntry != null) {
            currentEntry.setEtd(etd);
        }
    }

    public LocalDateTime getAisArrival() {
        return SafeAccess.getOrNull(currentEntry, Entry::getAisArrival);
    }

    public void setAisArrival(LocalDateTime aisArrival) {
        if (currentEntry != null) {
            currentEntry.setAisArrival(aisArrival);
        }
    }

    public LocalDateTime getAisDeparture() {
        return SafeAccess.getOrNull(currentEntry, Entry::getAisDeparture);
    }

    public void setAisDeparture(LocalDateTime aisDeparture) {
        if (currentEntry != null) {
            currentEntry.setAisDeparture(aisDeparture);
        }
    }

    public void addEntries(List<Entry> entries) {
        if (entries != null && !entries.isEmpty()) {
            for (Entry entry : entries) {
                addEntry(entry);
            }
        }
    }

    public void addEntry(Entry entry) {
        if (entry != null) {
            entry.setNoa(this);
            if (entries == null) {
                entries = new ArrayList<>();
            }
            entries.add(entry);
        }
    }

    public void addAndSetCurrentEntry(Entry entry) {
        addEntry(entry);
        this.currentEntry = entry;
    }

    public List<Provision> collectProvisions() {
        if (getEntries() == null) {
            return new ArrayList<>();
        }

        // toList() produces an ImmutableList
        return getEntries().stream()
                .flatMap(entry -> entry.getProvisions() == null ? Stream.of() : entry.getProvisions().stream())
                .collect(Collectors.toCollection(ArrayList::new));
    }
}
