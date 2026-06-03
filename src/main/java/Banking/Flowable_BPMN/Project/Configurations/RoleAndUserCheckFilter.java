package Banking.Flowable_BPMN.Project.Configurations;

import Banking.Flowable_BPMN.Project.Repositories.UserRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
@RequiredArgsConstructor
public class RoleAndUserCheckFilter extends OncePerRequestFilter {

    private final UserRepository userRepository;
    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
       String path = request.getServletPath();
        return path.endsWith("/tasks/stream") || path.endsWith("/api/tickets/new")
                || path.endsWith("/kpi/tickets/stream") || path.endsWith("/kpi/tickets/stream/status");
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain) throws ServletException, IOException {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Not authenticated");
            return;
        }
        if (auth.getPrincipal() instanceof Jwt jwt) {
            String keycloakId = jwt.getSubject();
            boolean exists = userRepository.existsByKeycloakId(keycloakId);
            if (!exists) {
                response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "User not registered in system");
                return;
            }
        }
        filterChain.doFilter(request, response);
    }
}
