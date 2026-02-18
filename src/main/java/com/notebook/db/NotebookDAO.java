package com.notebook.db;

import com.notebook.api.Notebook;
import com.notebook.core.NotebookStatus;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.sql.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class NotebookDAO {

    private final HikariDataSource ds;

    public NotebookDAO() {
        HikariConfig config = new HikariConfig();
        config.setJdbcUrl("jdbc:h2:mem:notebooks;DB_CLOSE_DELAY=-1");
        config.setUsername("sa");
        config.setPassword("");
        config.setMaximumPoolSize(50);
        config.setMinimumIdle(50);
        config.setConnectionTimeout(3000);
        config.addDataSourceProperty("cachePrepStmts", "true");
        config.addDataSourceProperty("prepStmtCacheSize", "250");
        config.addDataSourceProperty("prepStmtCacheSqlLimit", "2048");
        this.ds = new HikariDataSource(config);
        initSchema();
    }

    private void initSchema() {
        try (Connection conn = ds.getConnection();
             Statement stmt = conn.createStatement()) {
            stmt.execute("CREATE TABLE IF NOT EXISTS notebooks ("
                    + "id BIGINT AUTO_INCREMENT PRIMARY KEY, "
                    + "title VARCHAR(255) NOT NULL, "
                    + "description VARCHAR(1024), "
                    + "status VARCHAR(20) NOT NULL, "
                    + "created_at TIMESTAMP NOT NULL, "
                    + "updated_at TIMESTAMP NOT NULL)");
        } catch (SQLException e) {
            throw new RuntimeException("Failed to initialize schema", e);
        }
    }

    private Notebook mapRow(ResultSet rs) throws SQLException {
        Notebook n = new Notebook();
        n.setId(rs.getLong("id"));
        n.setTitle(rs.getString("title"));
        n.setDescription(rs.getString("description"));
        n.setStatus(NotebookStatus.valueOf(rs.getString("status")));
        n.setCreatedAt(rs.getTimestamp("created_at").toInstant());
        n.setUpdatedAt(rs.getTimestamp("updated_at").toInstant());
        return n;
    }

    public Optional<Notebook> findById(long id) {
        try (Connection conn = ds.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT * FROM notebooks WHERE id = ?")) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapRow(rs));
                }
                return Optional.empty();
            }
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public List<Notebook> findAll() {
        try (Connection conn = ds.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT * FROM notebooks ORDER BY created_at DESC");
             ResultSet rs = ps.executeQuery()) {
            List<Notebook> list = new ArrayList<>();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
            return list;
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public Notebook create(Notebook notebook) {
        Instant now = Instant.now();
        if (notebook.getStatus() == null) {
            notebook.setStatus(NotebookStatus.ACTIVE);
        }
        notebook.setCreatedAt(now);
        notebook.setUpdatedAt(now);

        try (Connection conn = ds.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "INSERT INTO notebooks (title, description, status, created_at, updated_at) VALUES (?, ?, ?, ?, ?)",
                     Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, notebook.getTitle());
            ps.setString(2, notebook.getDescription());
            ps.setString(3, notebook.getStatus().name());
            ps.setTimestamp(4, Timestamp.from(now));
            ps.setTimestamp(5, Timestamp.from(now));
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    notebook.setId(keys.getLong(1));
                }
            }
            return notebook;
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public Notebook update(Notebook notebook) {
        Instant now = Instant.now();
        notebook.setUpdatedAt(now);

        try (Connection conn = ds.getConnection();
             PreparedStatement ps = conn.prepareStatement(
                     "UPDATE notebooks SET title = ?, description = ?, status = ?, updated_at = ? WHERE id = ?")) {
            ps.setString(1, notebook.getTitle());
            ps.setString(2, notebook.getDescription());
            ps.setString(3, notebook.getStatus().name());
            ps.setTimestamp(4, Timestamp.from(now));
            ps.setLong(5, notebook.getId());
            ps.executeUpdate();
            return notebook;
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public void delete(long id) {
        try (Connection conn = ds.getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM notebooks WHERE id = ?")) {
            ps.setLong(1, id);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    public boolean isHealthy() {
        try (Connection conn = ds.getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT 1");
             ResultSet rs = ps.executeQuery()) {
            return rs.next();
        } catch (SQLException e) {
            return false;
        }
    }

    public void close() {
        if (ds != null && !ds.isClosed()) {
            ds.close();
        }
    }
}
