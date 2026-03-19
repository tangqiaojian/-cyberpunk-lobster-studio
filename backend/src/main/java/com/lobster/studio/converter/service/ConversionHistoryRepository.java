package com.lobster.studio.converter.service;

import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.List;

@Repository
public class ConversionHistoryRepository {

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private final JdbcTemplate jdbcTemplate;
    private volatile boolean initialized;

    public ConversionHistoryRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void save(String originalFilename, String outputZipName, String imageType, long imageSize) {
        try {
            ensureTable();
            jdbcTemplate.update(
                    """
                    INSERT INTO conversion_history (original_filename, output_zip_name, image_type, image_size, created_at)
                    VALUES (?, ?, ?, ?, ?)
                    """,
                    originalFilename,
                    outputZipName,
                    imageType,
                    imageSize,
                    LocalDateTime.now()
            );
        } catch (DataAccessException ignored) {
            // 数据库在当前环境不可用时不影响主流程，便于先预览首版。
        }
    }

    public List<ConversionHistoryItem> findRecent(int limit) {
        try {
            ensureTable();
            return jdbcTemplate.query(
                    """
                    SELECT id, original_filename, output_zip_name, image_type, image_size, created_at
                    FROM conversion_history
                    ORDER BY created_at DESC
                    LIMIT ?
                    """,
                    (rs, rowNum) -> mapRow(rs),
                    limit
            );
        } catch (DataAccessException ignored) {
            return Collections.emptyList();
        }
    }

    private void ensureTable() {
        if (initialized) {
            return;
        }
        jdbcTemplate.execute(
                """
                CREATE TABLE IF NOT EXISTS conversion_history (
                    id BIGSERIAL PRIMARY KEY,
                    original_filename VARCHAR(255) NOT NULL,
                    output_zip_name VARCHAR(255) NOT NULL,
                    image_type VARCHAR(100),
                    image_size BIGINT,
                    created_at TIMESTAMP NOT NULL
                )
                """
        );
        initialized = true;
    }

    private ConversionHistoryItem mapRow(ResultSet rs) throws SQLException {
        return new ConversionHistoryItem(
                rs.getLong("id"),
                rs.getString("original_filename"),
                rs.getString("output_zip_name"),
                rs.getString("image_type"),
                rs.getLong("image_size"),
                rs.getTimestamp("created_at").toLocalDateTime().format(DATE_TIME_FORMATTER)
        );
    }
}
