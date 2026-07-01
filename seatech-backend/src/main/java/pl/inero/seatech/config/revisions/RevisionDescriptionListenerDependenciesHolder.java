package pl.inero.seatech.config.revisions;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import pl.inero.commons.auth.boundary.AuthContext;

/**
 * RevisionDescriptionListener is instantiated by Hibernate using reflection, so we cannot use dependency injection
 * directly.
 */
@Component
@RequiredArgsConstructor
public class RevisionDescriptionListenerDependenciesHolder {
    private static AuthContext authContext;

    @Autowired
    public RevisionDescriptionListenerDependenciesHolder( AuthContext authContext) {
        RevisionDescriptionListenerDependenciesHolder.authContext = authContext;
    }

    static AuthContext getAuthContext() {
        return authContext;
    }
}
