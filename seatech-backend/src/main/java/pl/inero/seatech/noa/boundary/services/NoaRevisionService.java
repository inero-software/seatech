package pl.inero.seatech.noa.boundary.services;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.hibernate.envers.AuditReader;
import org.hibernate.envers.AuditReaderFactory;
import org.hibernate.envers.RevisionType;
import org.hibernate.envers.query.AuditEntity;
import org.springframework.stereotype.Service;
import pl.inero.seatech.noa.entity.*;

import java.util.List;

@Service
@RequiredArgsConstructor
public class NoaRevisionService {
    private final EntityManager entityManager;

    public Noa getPreviousVersion(Noa noa) {
        AuditReader auditReader = AuditReaderFactory.get(entityManager);
        List<Number> revisions = auditReader.getRevisions(Noa.class, noa.getId());

        if (revisions.size() < 2) {
            return null;
        }

        return findPreviousNoaRevision(auditReader, noa, revisions);
    }

    private Noa findPreviousNoaRevision(AuditReader auditReader, Noa noa, List<Number> revisions) {
        for (int i = revisions.size() - 2; i >= 0; i--) {
            Number revisionNumber = revisions.get(i);
            Noa tempNoaRevision = auditReader.find(Noa.class, noa.getId(), revisionNumber);
            return tempNoaRevision;
        }
        return null;
    }

    private void updateProvisionsAndQuantities(AuditReader auditReader, Number currentRevisionNumber, List<Provision> provisions) {
        updateProvisions(auditReader, currentRevisionNumber, provisions);
        updateQuantities(auditReader, currentRevisionNumber, provisions);
    }

    @SuppressWarnings("unchecked")
    private void updateProvisions(AuditReader auditReader, Number currentRevisionNumber, List<Provision> provisions) {
        List<Object[]> resultList = auditReader.createQuery()
                .forRevisionsOfEntity(Provision.class, false, true)
                .add(AuditEntity.revisionNumber().eq(currentRevisionNumber))
                .getResultList();

        for (Object[] result : resultList) {
            Provision provision = (Provision) result[0];
            RevisionType revType = (RevisionType) result[2];

            handleProvisionRevision(auditReader, currentRevisionNumber, provisions, provision, revType);
        }
    }

    private void handleProvisionRevision(AuditReader auditReader, Number currentRevisionNumber, List<Provision> provisions, Provision provision, RevisionType revType) {
        switch (revType.getRepresentation()) {
            case 0: // ADD
                provisions.removeIf(p -> p.getId() == provision.getId());
                break;
            case 1: // MOD
                provisions.removeIf(p -> p.getId() == provision.getId());
                provisions.add(provision);
                break;
            case 2: // DEL
                Provision previousVersion = findPreviousProvisionVersion(auditReader, provision, currentRevisionNumber);
                if (previousVersion != null) {
                    provisions.add(previousVersion);
                }
                break;
        }
    }

    private Provision findPreviousProvisionVersion(AuditReader auditReader, Provision provision, Number currentRevisionNumber) {
        Object[] previousVersion = (Object[]) auditReader.createQuery()
                .forRevisionsOfEntity(Provision.class, false, true)
                .add(AuditEntity.id().eq(provision.getId()))
                .add(AuditEntity.revisionNumber().ne(currentRevisionNumber))
                .addOrder(AuditEntity.revisionNumber().desc())
                .setMaxResults(1)
                .getSingleResult();
        return (Provision) previousVersion[0];
    }

    @SuppressWarnings("unchecked")
    private void updateQuantities(AuditReader auditReader, Number previousRevisionNumber, List<Provision> provisions) {
        List<Object[]> quantityResults = auditReader.createQuery()
                .forRevisionsOfEntity(Quantity.class, false, true)
                .add(AuditEntity.revisionNumber().eq(previousRevisionNumber))
                .getResultList();

        for (Object[] quantityResult : quantityResults) {
            Quantity quantity = (Quantity) quantityResult[0];
            mapQuantityToProvision(provisions, quantity);
        }
    }

    private void mapQuantityToProvision(List<Provision> provisions, Quantity quantity) {
        for (Provision provision : provisions) {
            if (quantity.getProvision() != null && provision.getId() == quantity.getProvision().getId()) {
                List<Quantity> newQuantities = provision.getQuantities();
                newQuantities.removeIf(q -> q.getUnit() != null && quantity.getUnit() != null && q.getUnit().getId() == quantity.getUnit().getId());
                newQuantities.add(quantity);
                provision.setQuantities(newQuantities);
            }
        }
    }
}
