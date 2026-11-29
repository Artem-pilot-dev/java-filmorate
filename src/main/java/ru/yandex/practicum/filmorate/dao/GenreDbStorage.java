package ru.yandex.practicum.filmorate.dao;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;
import ru.yandex.practicum.filmorate.dao.mapper.GenreRowMapper;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.model.Genre;

import java.util.List;

@Repository
public class GenreDbStorage {
    private static final GenreRowMapper GENRE_ROW_MAPPER = new GenreRowMapper();
    private final JdbcTemplate jdbc;

    public GenreDbStorage(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public List<Genre> getAllGenres() {
        String sql = """
                SELECT id, name FROM genre ORDER BY id""";
        return jdbc.query(sql, GENRE_ROW_MAPPER);
    }

    public Genre getGenreById(Integer id) {
        String sql = """
                SELECT id,name FROM genre WHERE id = ?""";
        return jdbc.query(sql, GENRE_ROW_MAPPER, id)
                .stream().findFirst()
                .orElseThrow(() -> new NotFoundException("Жанр с ID " + id + " не найден"));
    }
}
