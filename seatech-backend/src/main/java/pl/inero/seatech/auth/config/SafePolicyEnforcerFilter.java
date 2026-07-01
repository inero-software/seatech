package pl.inero.seatech.auth.config;

import jakarta.servlet.*;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.keycloak.adapters.authorization.integration.jakarta.ServletPolicyEnforcerFilter;
import org.keycloak.adapters.authorization.spi.ConfigurationResolver;

import java.io.IOException;
import java.util.List;
import java.util.Set;

@Slf4j
public class SafePolicyEnforcerFilter extends ServletPolicyEnforcerFilter {

    /**
     * Servlet paths that the application exposes without authentication. The Keycloak
     * Policy Enforcer is skipped for these to avoid spurious 403 responses on anonymous
     * requests (e.g. SockJS xhr_send / xhr_streaming POSTs that cannot carry an
     * Authorization header).
     *
     * <p>Must be kept in sync with the {@code .permitAll()} matchers declared in
     * {@link ResourceServerSecurityConfig#securityFilterChain}.
     */
    private static final List<String> PUBLIC_PATH_PREFIXES = List.of(
            "/socket/",
            "/error/",
            "/static/"
    );

    private static final Set<String> PUBLIC_EXACT_PATHS = Set.of(
            "/socket",
            "/error",
            "/health",
            "/quay",
            "/quay/occupancy"
    );

    public SafePolicyEnforcerFilter(ConfigurationResolver configResolver) {
        super(configResolver);
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpRequest = (HttpServletRequest) request;

        if (shouldBypassPolicyEnforcer(httpRequest, response)) {
            chain.doFilter(request, response);
            return;
        }

        super.doFilter(request, response, chain);
    }

    /**
     * Decides whether the Keycloak Policy Enforcer should be skipped for this request.
     *
     * <p>The enforcer is bypassed in the following cases:
     * <ol>
     *   <li><b>ERROR dispatch</b> — when Spring forwards to {@code /error}, the original
     *       request's Accept header is preserved. Letting the enforcer run again on a
     *       dispatch whose response state is already partially committed leads to
     *       rendering errors such as {@code HttpMessageNotWritableException} when the
     *       error attributes ({@code LinkedHashMap}) try to be serialized as
     *       {@code text/event-stream}.</li>
     *   <li><b>Response already committed</b> — the enforcer cannot meaningfully deny
     *       once the response has started being sent.</li>
     *   <li><b>Public path</b> — endpoints that {@link ResourceServerSecurityConfig}
     *       marks as {@code .permitAll()}. Without this skip the enforcer rejects
     *       anonymous requests to these endpoints with 403, because
     *       {@code keycloak.lazy-load-paths=true} combined with wildcard entries
     *       ({@code /socket/*}) resolves the path config via a server lookup that
     *       returns empty / fails, leaving {@code PolicyEnforcer.authorize()} with a
     *       {@code null} path config and triggering {@code handleAccessDenied}.</li>
     * </ol>
     */
    private boolean shouldBypassPolicyEnforcer(HttpServletRequest request, ServletResponse response) {
        if (request.getDispatcherType() == DispatcherType.ERROR) {
            return true;
        }

        if (response.isCommitted()) {
            return true;
        }

        return isPublicPath(request.getServletPath());
    }

    private static boolean isPublicPath(String servletPath) {
        if (servletPath == null) {
            return false;
        }

        if (PUBLIC_EXACT_PATHS.contains(servletPath)) {
            return true;
        }

        for (String prefix : PUBLIC_PATH_PREFIXES) {
            if (servletPath.startsWith(prefix)) {
                return true;
            }
        }

        return false;
    }
}
