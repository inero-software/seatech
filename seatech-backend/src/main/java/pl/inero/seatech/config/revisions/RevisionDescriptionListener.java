package pl.inero.seatech.config.revisions;

import org.hibernate.envers.RevisionListener;
import pl.inero.seatech.config.revisions.entity.RevisionDescription;
import pl.inero.commons.auth.boundary.AuthContext;

public class RevisionDescriptionListener implements RevisionListener {
    public static String SYSTEM_USER_ID = "seatech";

    @Override
    public void newRevision(Object revisionEntity) {
        AuthContext authContext = RevisionDescriptionListenerDependenciesHolder.getAuthContext();
        RevisionDescription revisionDescription = (RevisionDescription) revisionEntity;

        if (authContext != null) {
            String currentUserId = RevisionDescriptionListenerDependenciesHolder.getAuthContext().getSubject();
            revisionDescription.setUserId(currentUserId);
        } else {
            revisionDescription.setUserId(SYSTEM_USER_ID);
        }

        long timestamp = System.currentTimeMillis();
        revisionDescription.setRevtstmp(timestamp);
    }
}
