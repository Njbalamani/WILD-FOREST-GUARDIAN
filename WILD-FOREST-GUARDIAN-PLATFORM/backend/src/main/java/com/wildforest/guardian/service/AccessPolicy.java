package com.wildforest.guardian.service;

import com.wildforest.guardian.config.AppProperties;
import com.wildforest.guardian.domain.ConservationIncident;
import com.wildforest.guardian.domain.UserAccount;
import com.wildforest.guardian.repo.UserAccountRepository;
import org.locationtech.jts.geom.Coordinate;
import org.locationtech.jts.geom.GeometryFactory;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.PrecisionModel;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

import static com.wildforest.guardian.domain.Enums.Role;

@Service
public class AccessPolicy {
    private static final Set<Role> SENSITIVE_ROLES = Set.of(Role.ADMIN, Role.CONSERVATION_OFFICER);
    private static final Set<Role> CONFIDENTIAL_ROLES = Set.of(Role.ADMIN, Role.CONSERVATION_OFFICER, Role.AUDITOR);
    private final UserAccountRepository users;
    private final AppProperties properties;
    private final GeometryFactory factory = new GeometryFactory(new PrecisionModel(), 4326);

    public AccessPolicy(UserAccountRepository users, AppProperties properties) {
        this.users = users;
        this.properties = properties;
    }

    public String currentUsername() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            return "system";
        }
        return auth.getName();
    }

    public UserAccount currentUser() {
        return users.findByUsername(currentUsername()).orElse(null);
    }

    public UserAccount requireUser() {
        UserAccount user = currentUser();
        if (user == null) {
            throw new com.wildforest.guardian.exception.ApiException(
                    org.springframework.http.HttpStatus.UNAUTHORIZED, "Authenticated user account not found");
        }
        return user;
    }

    public Role currentRole() {
        UserAccount user = currentUser();
        return user == null ? null : user.getRole();
    }

    public boolean canViewSensitiveLocations() {
        UserAccount user = currentUser();
        if (user == null) return false;
        return user.isSensitiveLocationAccess() || SENSITIVE_ROLES.contains(user.getRole());
    }

    public boolean canViewIncident(ConservationIncident incident) {
        if (!incident.isConfidential()) return true;
        UserAccount user = currentUser();
        if (user == null) return false;
        return CONFIDENTIAL_ROLES.contains(user.getRole())
                || user.getUsername().equals(incident.getReportedBy())
                || user.getUsername().equals(incident.getAssignedTo());
    }

    public Point obscure(Point point) {
        if (point == null) return null;
        double grid = Math.max(0.001, properties.getSensitive().getGridDegrees());
        double lon = Math.round(point.getX() / grid) * grid;
        double lat = Math.round(point.getY() / grid) * grid;
        Point obscured = factory.createPoint(new Coordinate(lon, lat));
        obscured.setSRID(4326);
        return obscured;
    }

    public List<String> permissionsFor(UserAccount user) {
        if (user == null) return List.of();
        Role role = user.getRole();
        java.util.ArrayList<String> perms = new java.util.ArrayList<>(List.of("read:dashboard", "read:forests"));
        if (role != Role.AUDITOR) {
            perms.add("write:observations");
            perms.add("upload:evidence");
        }
        if (role == Role.ADMIN || role == Role.CONSERVATION_OFFICER) {
            perms.addAll(List.of("write:forests", "write:species", "verify:observations", "review:changes",
                    "manage:fire", "write:restoration", "manage:incidents", "read:sensitive"));
        }
        if (role == Role.RESEARCHER) {
            perms.addAll(List.of("classify:species", "verify:observations", "review:changes", "analyze:satellite",
                    "write:restoration"));
        }
        if (role == Role.FIELD_WORKER) {
            perms.addAll(List.of("classify:species", "write:restoration", "report:incidents"));
        }
        if (role == Role.ADMIN || role == Role.AUDITOR) {
            perms.add("read:audit");
        }
        if (role == Role.ADMIN) {
            perms.add("manage:users");
            perms.add("upload:satellite");
        } else if (role != Role.AUDITOR) {
            perms.add("upload:satellite");
        }
        if (canViewSensitiveFor(user)) {
            perms.add("read:sensitive");
        }
        return perms;
    }

    public boolean canViewSensitiveFor(UserAccount user) {
        return user != null && (user.isSensitiveLocationAccess() || SENSITIVE_ROLES.contains(user.getRole()));
    }

    public boolean canViewSensitiveThreatened() {
        UserAccount user = currentUser();
        return canViewSensitiveFor(user);
    }

    public boolean canVerify() {
        UserAccount user = currentUser();
        if (user == null) return false;
        return user.getRole() == Role.ADMIN || user.getRole() == Role.CONSERVATION_OFFICER || user.getRole() == Role.RESEARCHER;
    }
}
