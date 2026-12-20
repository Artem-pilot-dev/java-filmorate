package ru.yandex.practicum.filmorate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import ru.yandex.practicum.filmorate.dao.DirectorDbStorage;
import ru.yandex.practicum.filmorate.model.Director;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@JdbcTest
@Import({DirectorDbStorage.class})
public class DirectorDbStorageTest {
    @Autowired
    private DirectorDbStorage directorDbStorage;
    @Autowired
    private JdbcTemplate jdbc;
    private static final Long TEST_DIRECTOR_ID = 125L;
    private static final String TEST_DIRECTOR_NAME_ONE = "Гай Ричи";
    private static final String TEST_DIRECTOR_NAME_TWO = "Квентин Тарантино";
    private static final Long TEST_FILM_ID = 200L;
    private static final String TEST_FILM_NAME = "Большой куш";
    private static final int TEST_FILM_DURATION = 104;


    private Director buildDirector(String name) {
        Director director = new Director();
        director.setName(name);
        return director;
    }

    @Test
    void shouldCreateDirector() {
        Director director = directorDbStorage.createDirector(buildDirector(TEST_DIRECTOR_NAME_ONE));
        assertNotNull(director.getId());
        String sql = """
                SELECT name
                FROM directors
                WHERE id = ?
                """;
        String nameOfDirector = jdbc.queryForObject(sql, String.class, director.getId());
        assertEquals(TEST_DIRECTOR_NAME_ONE, nameOfDirector);
    }

    @Test
    void shouldGetAllDirectors() {
        List<String> namesDirector = List.of( TEST_DIRECTOR_NAME_ONE, TEST_DIRECTOR_NAME_TWO);
        String sql = """
                INSERT INTO directors (name)
                VALUES (?),(?)""";
        int countDirectors = jdbc.update(sql, namesDirector.toArray());
        List<String> directors = directorDbStorage.getAllDirectors().stream().map(Director::getName).toList();
        assertEquals(2, countDirectors);
        assertEquals(2, directors.size());
        assertTrue(directors.containsAll(namesDirector));
    }

    @Test
    void shouldGetDirectorById() {
        String sql = """
                INSERT INTO directors (id, name)
                VALUES (?, ?)""";
        jdbc.update(sql, TEST_DIRECTOR_ID, TEST_DIRECTOR_NAME_ONE);
        Optional<Director> director = directorDbStorage.getDirectorById(TEST_DIRECTOR_ID);
        Director actualDirector = director.orElseThrow();
        assertEquals(TEST_DIRECTOR_NAME_ONE, actualDirector.getName());
        assertEquals(TEST_DIRECTOR_ID, actualDirector.getId());
    }

    @Test
    void shouldReturnEmptyWhenDirectorNotFound() {
        Optional<Director> director = directorDbStorage.getDirectorById(TEST_DIRECTOR_ID);
        assertTrue(director.isEmpty());
    }

    @Test
    void shouldUpdateDirector() {
        String sql = """
                INSERT INTO directors (id, name)
                VALUES (?,?)""";
        jdbc.update(sql, TEST_DIRECTOR_ID, TEST_DIRECTOR_NAME_ONE);
        Director director = buildDirector(TEST_DIRECTOR_NAME_TWO);
        director.setId(TEST_DIRECTOR_ID);
        boolean updated = directorDbStorage.updateDirector(director);
        assertTrue(updated);
        String selectSql = """
                SELECT name
                FROM directors
                WHERE id = ?""";
        String nameAfterUpdate = jdbc.queryForObject(selectSql, String.class, TEST_DIRECTOR_ID);
        assertEquals(TEST_DIRECTOR_NAME_TWO, nameAfterUpdate);
    }

    @Test
    void shouldNotUpdateNonExistingDirector() {
        Director director = buildDirector(TEST_DIRECTOR_NAME_ONE);
        director.setId(TEST_DIRECTOR_ID);
        boolean checkUpdate = directorDbStorage.updateDirector(director);
        assertFalse(checkUpdate);
    }

    @Test
    void shouldDeleteDirector() {
        String sql = """
                INSERT INTO directors (id, name)
                VALUES(?,?)
                """;
        jdbc.update(sql, TEST_DIRECTOR_ID, TEST_DIRECTOR_NAME_ONE);
        boolean deleted = directorDbStorage.deleteDirector(TEST_DIRECTOR_ID);
        assertTrue(deleted);
        String selectSql = """
                SELECT COUNT(*)
                FROM directors
                WHERE id = ?""";
        Long count = jdbc.queryForObject(selectSql, Long.class, TEST_DIRECTOR_ID);
        assertEquals(0L, count);
    }

    @Test
    void shouldNotDeleteNonExistingDirector() {
        boolean deleted = directorDbStorage.deleteDirector(TEST_DIRECTOR_ID);
        assertFalse(deleted);
    }

    @Test
    void shouldDeleteDirectorAndKeepFilm() {
        String insertFilmSql = """
                INSERT INTO films (id, name, duration)
                VALUES (?,?,?)""";
        jdbc.update(insertFilmSql, TEST_FILM_ID, TEST_FILM_NAME, TEST_FILM_DURATION);

        String insertDirectorSql = """
                INSERT INTO directors (id, name)
                VALUES (?,?)
                """;

        jdbc.update(insertDirectorSql, TEST_DIRECTOR_ID, TEST_DIRECTOR_NAME_ONE);
        String insertRelationSql = """
                INSERT INTO film_directors (id_film, id_director)
                VALUES (?,?)""";

        jdbc.update(insertRelationSql, TEST_FILM_ID, TEST_DIRECTOR_ID);
        boolean deleted = directorDbStorage.deleteDirector(TEST_DIRECTOR_ID);
        assertTrue(deleted);

        String countDirectorSql = """
                SELECT COUNT(*)
                FROM directors
                WHERE id =?""";
        Long countDirector = jdbc.queryForObject(countDirectorSql, Long.class, TEST_DIRECTOR_ID);
        assertEquals(0L, countDirector);

        String countRelationsSql = """
                SELECT COUNT(*)
                FROM film_directors
                WHERE id_director = ?""";
        Long countFilmDirectors = jdbc.queryForObject(countRelationsSql, Long.class, TEST_DIRECTOR_ID);
        assertEquals(0L, countFilmDirectors);

        String countFilmSql = """
                SELECT COUNT(*)
                FROM films
                WHERE id = ?""";
        Long countFilm = jdbc.queryForObject(countFilmSql, Long.class, TEST_FILM_ID);
        assertEquals(1L, countFilm);
    }
}
