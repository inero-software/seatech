package pl.inero.seatech.noa.boundary.services;

import jakarta.persistence.EntityManager;
import jakarta.validation.constraints.NotNull;
import lombok.RequiredArgsConstructor;
import lombok.extern.java.Log;
import org.hibernate.envers.AuditReader;
import org.hibernate.envers.AuditReaderFactory;
import org.hibernate.envers.query.AuditEntity;
import org.springframework.stereotype.Service;
import pl.inero.seatech.config.revisions.entity.RevisionDescription;
import pl.inero.seatech.noa.boundary.controllers.dto.EntryDTO;
import pl.inero.seatech.noa.boundary.controllers.dto.NoaDTO;
import pl.inero.seatech.noa.boundary.controllers.dto.ProposedDockingPositionDTO;
import pl.inero.seatech.noa.boundary.mappers.NoaMapper;
import pl.inero.seatech.noa.boundary.mappers.ProposedDockingRepositoryMapper;
import pl.inero.seatech.noa.entity.Entry;
import pl.inero.seatech.noa.entity.Noa;
import pl.inero.seatech.noa.entity.ProposedDockingPosition;

import java.util.List;

import static pl.inero.seatech.config.revisions.RevisionDescriptionListener.SYSTEM_USER_ID;

@Service
@Log
@RequiredArgsConstructor
public class NoaRevisionService {
    private final EntityManager entityManager;
    private final NoaMapper noaMapper;
    private final ProposedDockingRepositoryMapper proposedDockingRepositoryMapper;

    public record NoaWithAutomationFlag(NoaDTO noaDTO, Boolean wasAutomated) {
    }

    private record NoaWithRevision(Noa noa, Number revisionNumber, Boolean wasAutomated) {
    }

    public NoaWithAutomationFlag getPreviousVersion(@NotNull Noa noa) {
        AuditReader auditReader = AuditReaderFactory.get(entityManager);
        List<Number> revisions = auditReader.getRevisions(Noa.class, noa.getId());

        if (revisions == null || revisions.size() < 2) {
            return null;
        }
        Number previousRevision = revisions.get(revisions.size() - 2);
        Noa previousNoa = auditReader.find(Noa.class, noa.getId(), previousRevision);
        Boolean wasAutomated = changesMadeAutomatically(previousRevision);

        NoaWithRevision internalData = new NoaWithRevision(previousNoa, previousRevision, wasAutomated);

        NoaDTO previousVersionDTO = mapToDTOWithProposedDockingPosition(internalData);

        return new NoaWithAutomationFlag(previousVersionDTO, wasAutomated);
    }

    private ProposedDockingPosition loadProposedDockingPositionForEntry(AuditReader auditReader, Entry entry, Number revisionNumber) {
        if (entry == null || entry.getId() <= 0) {
            return null;
        }

        List<?> results = auditReader.createQuery()
                .forRevisionsOfEntity(ProposedDockingPosition.class, true, true)
                .add(AuditEntity.relatedId("entry").eq(entry.getId()))
                .add(AuditEntity.revisionNumber().le(revisionNumber))
                .addOrder(AuditEntity.revisionNumber().desc())
                .setMaxResults(1)
                .getResultList();

        if (!results.isEmpty()) {
            return (ProposedDockingPosition) results.getFirst();
        }

        return null;
    }

    public Boolean changesMadeAutomatically(Number revisionNumber) {
        AuditReader auditReader = AuditReaderFactory.get(entityManager);
        RevisionDescription revInfo = auditReader.findRevision(RevisionDescription.class, revisionNumber);

        return revInfo != null && SYSTEM_USER_ID.equals(revInfo.getUserId());
    }

    private NoaDTO mapToDTOWithProposedDockingPosition(NoaWithRevision data) {
        if (data == null || data.noa() == null) {
            return null;
        }

        NoaDTO noaDTO = noaMapper.mapToDTO(data.noa());
        addPreviousProposedDockingPosition(data, noaDTO);

        return noaDTO;
    }

    private void addPreviousProposedDockingPosition(NoaWithRevision data, NoaDTO noaDTO) {
        AuditReader auditReader = AuditReaderFactory.get(entityManager);

        for (EntryDTO entryDTO : noaDTO.getEntries()) {
            Entry historicalEntry = data.noa().getEntries().stream()
                    .filter(e -> e.getBid().equals(entryDTO.getBid()))
                    .findFirst()
                    .orElse(null);

            if (historicalEntry == null) {
                continue;
            }

            ProposedDockingPosition historicalPosition = loadProposedDockingPositionForEntry(
                    auditReader,
                    historicalEntry,
                    data.revisionNumber()
            );

            if (historicalPosition == null) {
                continue;
            }

            ProposedDockingPositionDTO positionDTO = proposedDockingRepositoryMapper.safeMapToDTO(
                    historicalPosition,
                    new ProposedDockingRepositoryMapper.ProposedDockingPositionMappingContext(historicalEntry.getId())
            );
            entryDTO.setProposedDockingPosition(positionDTO);
        }
    }
}
