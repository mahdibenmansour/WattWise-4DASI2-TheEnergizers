package tn.wattwise.marketplace;


import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.FORBIDDEN;

public final class Actor {
    private Actor() {}
    public static String id() { return SecurityContextHolder.getContext().getAuthentication().getName(); }
    public static boolean admin() {
        return SecurityContextHolder.getContext().getAuthentication().getAuthorities().stream()
            .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));
    }
    public static void requireAdmin() { if (!admin()) throw new ResponseStatusException(FORBIDDEN, "Admin role required"); }
    public static void owner(String id) {
        if (!id().equals(id)) throw new ResponseStatusException(FORBIDDEN, "Only the owner can do this");
    }
}
