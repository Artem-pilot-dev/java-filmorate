package ru.yandex.practicum.filmorate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import ru.yandex.practicum.filmorate.controller.FilmController;
import ru.yandex.practicum.filmorate.dao.DirectorDbStorage;
import ru.yandex.practicum.filmorate.dao.FilmDbStorage;
import ru.yandex.practicum.filmorate.dao.GenreDbStorage;
import ru.yandex.practicum.filmorate.dao.MpaDbStorage;
import ru.yandex.practicum.filmorate.dao.UserDbStorage;
import ru.yandex.practicum.filmorate.dto.FilmResponseDto;
import ru.yandex.practicum.filmorate.exception.ValidationException;
import ru.yandex.practicum.filmorate.service.FilmService;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;


@JdbcTest
@Import({
        FilmController.class, FilmService.class,
        FilmDbStorage.class, UserDbStorage.class,
        DirectorDbStorage.class, GenreDbStorage.class,
        MpaDbStorage.class
})
public class FilmSearchTest {
    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private FilmController filmController;

    private static final int TEST_FILM_DURATION = 60;
    private static final Long TEST_FILM_ID_FIRST = 1L;
    private static final Long TEST_FILM_ID_SECOND = 2L;
    private static final Long TEST_FILM_ID_THIRD = 3L;
    private static final Long TEST_FILM_ID_FOURTH = 4L;
    private static final Long TEST_FILM_ID_FIFTH = 5L;
    private static final String TEST_FILM_NAME_FIRST = "Двойной удар";
    private static final String TEST_FILM_NAME_SECOND = "Титаник";
    private static final String TEST_FILM_NAME_THIRD = "Человек паук";
    private static final String TEST_FILM_NAME_FOURTH = "Железный человек";
    private static final String TEST_FILM_NAME_FIFTH = "Затмение";
    private static final Long TEST_USER_ID_FIRST = 1L;
    private static final Long TEST_USER_ID_SECOND = 2L;
    private static final Long TEST_USER_ID_THIRD = 3L;
    private static final String TEST_USER_LOGIN_FIRST = "Lion";
    private static final String TEST_USER_LOGIN_SECOND = "Spider";
    private static final String TEST_USER_LOGIN_THIRD = "Monkey";
    private static final String TEST_DIRECTOR_NAME_FIRST = "Кристофер Нолан";
    private static final String TEST_DIRECTOR_NAME_SECOND = "Стивен Спилберг";
    private static final Long TEST_DIRECTOR_ID_FIRST = 1L;
    private static final Long TEST_DIRECTOR_ID_SECOND = 2L;
    private static final String QUERY = "чел";

    @BeforeEach
    void setUp() {
        insertFilm(TEST_FILM_ID_FIRST, TEST_FILM_NAME_FIRST);
        insertFilm(TEST_FILM_ID_SECOND, TEST_FILM_NAME_SECOND);
        insertFilm(TEST_FILM_ID_THIRD, TEST_FILM_NAME_THIRD);
        insertFilm(TEST_FILM_ID_FOURTH, TEST_FILM_NAME_FOURTH);
        insertFilm(TEST_FILM_ID_FIFTH, TEST_FILM_NAME_FIFTH);

        insertUser(TEST_USER_ID_FIRST, TEST_USER_LOGIN_FIRST);
        insertUser(TEST_USER_ID_SECOND, TEST_USER_LOGIN_SECOND);
        insertUser(TEST_USER_ID_THIRD, TEST_USER_LOGIN_THIRD);

        insertDirector(TEST_DIRECTOR_ID_FIRST, TEST_DIRECTOR_NAME_FIRST);
        insertDirector(TEST_DIRECTOR_ID_SECOND, TEST_DIRECTOR_NAME_SECOND);

        linkFilmAndDirector(TEST_FILM_ID_FIRST, TEST_DIRECTOR_ID_SECOND);
        linkFilmAndDirector(TEST_FILM_ID_FIRST, TEST_DIRECTOR_ID_FIRST);
        linkFilmAndDirector(TEST_FILM_ID_SECOND, TEST_DIRECTOR_ID_FIRST);
        linkFilmAndDirector(TEST_FILM_ID_THIRD, TEST_DIRECTOR_ID_FIRST);
        linkFilmAndDirector(TEST_FILM_ID_FIFTH, TEST_DIRECTOR_ID_SECOND);

        insertLike(TEST_FILM_ID_FIRST, TEST_USER_ID_THIRD);
        insertLike(TEST_FILM_ID_FIRST, TEST_USER_ID_SECOND);
        insertLike(TEST_FILM_ID_SECOND, TEST_USER_ID_FIRST);
        insertLike(TEST_FILM_ID_THIRD, TEST_USER_ID_FIRST);
        insertLike(TEST_FILM_ID_THIRD, TEST_USER_ID_SECOND);
        insertLike(TEST_FILM_ID_THIRD, TEST_USER_ID_THIRD);
        insertLike(TEST_FILM_ID_FIFTH, TEST_USER_ID_SECOND);

    }

    private void insertFilm(Long id, String name) {
        String sql = """
                INSERT INTO films (id,name,duration)
                VALUES (?, ?, ?)""";
        jdbc.update(sql, id, name, TEST_FILM_DURATION);
    }

    private void insertUser(Long id, String login) {
        String sql = """
                INSERT INTO users (id, login, email)
                VALUES (?, ?, ?)""";
        jdbc.update(sql, id, login, login + "@example.com");
    }

    private void insertDirector(Long id, String name) {
        String sql = """
                INSERT INTO directors (id, name)
                VALUES (?, ?)""";
        jdbc.update(sql, id, name);
    }

    private void linkFilmAndDirector(Long filmId, Long directorId) {
        String sql = """
                INSERT INTO film_directors (id_film, id_director)
                VALUES (?, ?)""";
        jdbc.update(sql, filmId, directorId);
    }

    private void insertLike(Long filmId, Long userId) {
        String sql = """
                INSERT INTO film_likes (id_film, id_user)
                VALUES (?, ?)""";
        jdbc.update(sql, filmId, userId);
    }

    @Test
    void shouldFindFilmsByTitle() {
        Set<String> by = Set.of("title");
        ResponseEntity<List<FilmResponseDto>> response = filmController.getFilmsByDirectorOrTitle("челов", by);

        assertNotNull(response.getBody());
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(List.of(TEST_FILM_NAME_THIRD, TEST_FILM_NAME_FOURTH), response.getBody()
                .stream().map(FilmResponseDto::getName).toList());
    }

    @Test
    void shouldFindFilmsByDirector() {
        Set<String> by = Set.of("director");
        ResponseEntity<List<FilmResponseDto>> response = filmController.getFilmsByDirectorOrTitle("КрИсТоФ", by);
        assertNotNull(response.getBody());
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(List.of(TEST_FILM_NAME_THIRD, TEST_FILM_NAME_FIRST, TEST_FILM_NAME_SECOND), response
                .getBody().stream().map(FilmResponseDto::getName).toList());
    }

    @Test
    void shouldFindFilmsByTitleAndDirector() {
        Set<String> by = Set.of("title", "director");
        ResponseEntity<List<FilmResponseDto>> response = filmController.getFilmsByDirectorOrTitle("о", by);
        assertNotNull(response.getBody());
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertEquals(List.of(TEST_FILM_NAME_THIRD, TEST_FILM_NAME_FIRST, TEST_FILM_NAME_SECOND, TEST_FILM_NAME_FOURTH),
                response.getBody().stream().map(FilmResponseDto::getName).toList());
    }

    @Test
    void shouldReturnEmptyListWhenNoFilmsFound() {
        Set<String> by = Set.of("title", "director");
        ResponseEntity<List<FilmResponseDto>> response = filmController.getFilmsByDirectorOrTitle("пяпв", by);
        assertNotNull(response.getBody());
        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertTrue(response.getBody().isEmpty());
    }

    @Test
    void shouldRejectEmptyQuery() {
        Set<String> by = Set.of("title");
        assertThrows(ValidationException.class, () -> filmController.getFilmsByDirectorOrTitle("", by));
    }

    @Test
    void shouldRejectBlankQuery() {
        Set<String> by = Set.of("title");
        assertThrows(ValidationException.class, () -> filmController.getFilmsByDirectorOrTitle(" ", by));
    }

    @Test
    void shouldRejectNullQuery() {
        Set<String> by = Set.of("title");
        assertThrows(ValidationException.class, () -> filmController.getFilmsByDirectorOrTitle(null, by));
    }

    @Test
    void shouldRejectEmptyCriteria() {
        Set<String> by = Set.of();
        assertThrows(ValidationException.class, () -> filmController.getFilmsByDirectorOrTitle(QUERY, by));
    }

    @Test
    void shouldRejectNullCriteria() {
        assertThrows(ValidationException.class, () -> filmController.getFilmsByDirectorOrTitle(QUERY, null));
    }

    @Test
    void shouldRejectUnknownCriteria() {
        Set<String> by = Set.of("unknown");
        assertThrows(ValidationException.class, () -> filmController.getFilmsByDirectorOrTitle(QUERY, by));
    }

    @Test
    void shouldRejectMixedCriteria() {
        Set<String> by = Set.of("title", "unknown");
        assertThrows(ValidationException.class, () -> filmController.getFilmsByDirectorOrTitle(QUERY, by));
    }

}
