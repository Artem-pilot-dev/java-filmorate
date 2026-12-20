package ru.yandex.practicum.filmorate.dao;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import ru.yandex.practicum.filmorate.dao.mapper.DirectorRowMapper;
import ru.yandex.practicum.filmorate.model.Director;
import ru.yandex.practicum.filmorate.storage.DirectorStorage;

import java.sql.PreparedStatement;
import java.util.List;
import java.util.Optional;

@RequiredArgsConstructor
@Repository
public class DirectorDbStorage implements DirectorStorage {
    private static final DirectorRowMapper DIRECTOR_ROW_MAPPER = new DirectorRowMapper();
    private final JdbcTemplate jdbc;

    @Override
    public List<Director> getAllDirectors() {
        String sql = """
                SELECT id, name 
                FROM directors 
                ORDER BY id
                """;
        return jdbc.query(sql, DIRECTOR_ROW_MAPPER);
    }

    @Override
    public Optional<Director> getDirectorById(Long id) {
        String sql = """
                SELECT id, name
                FROM directors 
                WHERE id = ?
                """;
        return jdbc.query(sql, DIRECTOR_ROW_MAPPER, id).stream()
                .findFirst();
    }

    @Override
    public Director createDirector(Director director) {
        String sql = """
                INSERT INTO directors (name)
                VALUES(?)
                """;
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(sql, new String[]{"ID"});
            statement.setString(1, director.getName());
            return statement;
        }, keyHolder);
        Number id = keyHolder.getKey();
        if (id == null) {
            throw new IllegalStateException("База не вернула ID режиссера");
        }
        director.setId(id.longValue());
        return director;
    }

    @Override
    public boolean updateDirector(Director director) {
        String sql = """
                UPDATE directors
                SET name = ?
                WHERE id = ?""";
        return jdbc.update(sql, director.getName(), director.getId()) == 1;
    }

    @Override
    public boolean deleteDirector(Long id) {
        String sql = """
                DELETE FROM directors
                WHERE id = ?""";
        return jdbc.update(sql, id) == 1;
    }
}
