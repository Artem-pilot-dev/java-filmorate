package ru.yandex.practicum.filmorate.dao;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import ru.yandex.practicum.filmorate.dao.mapper.MpaRowMapper;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.model.Mpa;

import java.util.List;

@Repository
public class MpaDbStorage {
    private static final MpaRowMapper MPA_ROW_MAPPER = new MpaRowMapper();
    private final JdbcTemplate jdbc;

    public MpaDbStorage(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Mpa> getAllMpa() {
        String sql = """
                SELECT id,code
                FROM ratings
                ORDER BY id
                """;
        return jdbc.query(sql, MPA_ROW_MAPPER);
    }

    public Mpa getMpaById(Integer id) {
        String sql = """
                SELECT id,code
                 FROM ratings
                 WHERE id = ?""";
        return jdbc.query(sql, MPA_ROW_MAPPER, id)
                .stream().findFirst()
                .orElseThrow(() -> new NotFoundException("Code с ID " + id + " не найден"));
    }
}
