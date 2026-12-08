package tn.wattwise.marketplace;


import java.util.List;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.DataClassRowMapper;
import org.springframework.stereotype.Repository;
import org.springframework.web.server.ResponseStatusException;
import static org.springframework.http.HttpStatus.NOT_FOUND;

/** Parameterized SQL only. PostgreSQL constraints are the final concurrency safeguard. */
@Repository
public class MarketplaceRepository {
    private final JdbcTemplate jdbc;
    public MarketplaceRepository(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    public <T> List<T> list(Class<T> type, String sql, Object... args) {
        return jdbc.query(sql, new DataClassRowMapper<>(type), args);
    }
    public <T> T one(Class<T> type, String sql, Object... args) {
        var rows = list(type, sql, args);
        if (rows.isEmpty()) throw new ResponseStatusException(NOT_FOUND, "Record not found");
        return rows.get(0);
    }
    public int update(String sql, Object... args) { return jdbc.update(sql, args); }
    public long id(String sql, Object... args) { return jdbc.queryForObject(sql, Long.class, args); }
}
