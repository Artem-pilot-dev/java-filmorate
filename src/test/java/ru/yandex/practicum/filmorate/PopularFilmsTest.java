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
import ru.yandex.practicum.filmorate.dao.EventDbStorage;
import ru.yandex.practicum.filmorate.dao.FilmDbStorage;
import ru.yandex.practicum.filmorate.dao.GenreDbStorage;
import ru.yandex.practicum.filmorate.dao.MpaDbStorage;
import ru.yandex.practicum.filmorate.dao.UserDbStorage;
import ru.yandex.practicum.filmorate.dto.FilmResponseDto;
import ru.yandex.practicum.filmorate.exception.ValidationException;
import ru.yandex.practicum.filmorate.service.EventService;
import ru.yandex.practicum.filmorate.service.FilmService;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Import({FilmController.class, FilmService.class,
        FilmDbStorage.class, UserDbStorage.class,
        DirectorDbStorage.class, GenreDbStorage.class,
        MpaDbStorage.class, EventService.class,
        EventDbStorage.class})
@JdbcTest
public class PopularFilmsTest {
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
    private static final LocalDate TEST_FILM_RELEASE_DATE_2020 = LocalDate.of(2020, 1, 1);
    private static final LocalDate TEST_FILM_RELEASE_DATE_2021 = LocalDate.of(2021, 1, 1);
    private static final Integer TEST_GENRE_ID_FIRST = 1;
    private static final Integer TEST_GENRE_ID_SECOND = 2;

    @BeforeEach
    void setUp() {
        insertFilm(TEST_FILM_ID_FIRST, TEST_FILM_NAME_FIRST, TEST_FILM_RELEASE_DATE_2020);
        insertFilm(TEST_FILM_ID_SECOND, TEST_FILM_NAME_SECOND, TEST_FILM_RELEASE_DATE_2020);
        insertFilm(TEST_FILM_ID_THIRD, TEST_FILM_NAME_THIRD, TEST_FILM_RELEASE_DATE_2021);
        insertFilm(TEST_FILM_ID_FOURTH, TEST_FILM_NAME_FOURTH, TEST_FILM_RELEASE_DATE_2020);
        insertFilm(TEST_FILM_ID_FIFTH, TEST_FILM_NAME_FIFTH, TEST_FILM_RELEASE_DATE_2021);

        insertUser(TEST_USER_ID_FIRST, TEST_USER_LOGIN_FIRST);
        insertUser(TEST_USER_ID_SECOND, TEST_USER_LOGIN_SECOND);
        insertUser(TEST_USER_ID_THIRD, TEST_USER_LOGIN_THIRD);

        insertGenre(TEST_FILM_ID_FIRST, TEST_GENRE_ID_FIRST);
        insertGenre(TEST_FILM_ID_FIRST, TEST_GENRE_ID_SECOND);
        insertGenre(TEST_FILM_ID_SECOND, TEST_GENRE_ID_SECOND);
        insertGenre(TEST_FILM_ID_THIRD, TEST_GENRE_ID_FIRST);
        insertGenre(TEST_FILM_ID_FOURTH, TEST_GENRE_ID_FIRST);

        insertLike(TEST_FILM_ID_FIRST, TEST_USER_ID_FIRST);
        insertLike(TEST_FILM_ID_FIRST, TEST_USER_ID_SECOND);
        insertLike(TEST_FILM_ID_FIRST, TEST_USER_ID_THIRD);
        insertLike(TEST_FILM_ID_SECOND, TEST_USER_ID_FIRST);
        insertLike(TEST_FILM_ID_THIRD, TEST_USER_ID_SECOND);
        insertLike(TEST_FILM_ID_THIRD, TEST_USER_ID_THIRD);
        insertLike(TEST_FILM_ID_FIFTH, TEST_USER_ID_FIRST);
    }

    private void insertFilm(Long id, String name, LocalDate releaseDate) {
        String sql = """
                INSERT INTO films (id, name, release_date, duration)
                VALUES (?, ?, ?, ?)""";
        jdbc.update(sql, id, name, releaseDate, TEST_FILM_DURATION);
    }

    private void insertUser(Long id, String login) {
        String sql = """
                INSERT INTO users (id, login, email)
                VALUES (?, ?, ?)""";
        jdbc.update(sql, id, login, login + "@example.com");
    }

    private void insertGenre(Long filmId, Integer genreId) {
        String sql = """
                INSERT INTO film_genres (id_film, id_genre)
                VALUES (?, ?)""";
        jdbc.update(sql, filmId, genreId);
    }

    private void insertLike(Long filmId, Long userId) {
        String sql = """
                INSERT INTO film_likes (id_film, id_user)
                VALUES (?, ?)""";
        jdbc.update(sql, filmId, userId);
    }

    @Test
    void shouldGetPopularFilmsWithoutFilters() {
        ResponseEntity<List<FilmResponseDto>> filmResponse = filmController
                .getPopularFilms(5, null, null);
        assertNotNull(filmResponse.getBody());
        assertEquals(HttpStatus.OK, filmResponse.getStatusCode());
        List<Long> filmsId = filmResponse.getBody().stream().map(FilmResponseDto::getId).toList();
        assertEquals(List.of(TEST_FILM_ID_FIRST, TEST_FILM_ID_THIRD,
                TEST_FILM_ID_SECOND, TEST_FILM_ID_FIFTH,
                TEST_FILM_ID_FOURTH), filmsId);
    }

    @Test
    void shouldGetPopularFilmsByGenre() {
        ResponseEntity<List<FilmResponseDto>> filmResponse = filmController
                .getPopularFilms(5, TEST_GENRE_ID_FIRST, null);
        assertNotNull(filmResponse.getBody());
        assertEquals(HttpStatus.OK, filmResponse.getStatusCode());
        List<Long> filmsIdByGenre = filmResponse.getBody().stream().map(FilmResponseDto::getId).toList();
        assertEquals(List.of(TEST_FILM_ID_FIRST, TEST_FILM_ID_THIRD, TEST_FILM_ID_FOURTH), filmsIdByGenre);
    }

    @Test
    void shouldGetPopularFilmsByYear() {
        ResponseEntity<List<FilmResponseDto>> filmResponse = filmController
                .getPopularFilms(5, null, TEST_FILM_RELEASE_DATE_2020.getYear());
        assertNotNull(filmResponse.getBody());
        assertEquals(HttpStatus.OK, filmResponse.getStatusCode());
        List<Long> filmsIdByYear = filmResponse.getBody().stream().map(FilmResponseDto::getId).toList();
        assertEquals(List.of(TEST_FILM_ID_FIRST, TEST_FILM_ID_SECOND, TEST_FILM_ID_FOURTH), filmsIdByYear);
    }

    @Test
    void shouldGetPopularFilmsByGenreAndYear() {
        ResponseEntity<List<FilmResponseDto>> filmResponse = filmController
                .getPopularFilms(5, TEST_GENRE_ID_FIRST, TEST_FILM_RELEASE_DATE_2020.getYear());
        assertNotNull(filmResponse.getBody());
        assertEquals(HttpStatus.OK, filmResponse.getStatusCode());
        List<Long> filmsIdByGenreAndYear = filmResponse.getBody().stream().map(FilmResponseDto::getId).toList();
        assertEquals(List.of(TEST_FILM_ID_FIRST, TEST_FILM_ID_FOURTH), filmsIdByGenreAndYear);
    }

    @Test
    void shouldLimitPopularFilmsCount() {
        ResponseEntity<List<FilmResponseDto>> filmResponse = filmController
                .getPopularFilms(2, TEST_GENRE_ID_FIRST, null);
        assertNotNull(filmResponse.getBody());
        assertEquals(HttpStatus.OK, filmResponse.getStatusCode());
        List<Long> filmsIdByCount = filmResponse.getBody().stream().map(FilmResponseDto::getId).toList();
        assertEquals(List.of(TEST_FILM_ID_FIRST, TEST_FILM_ID_THIRD), filmsIdByCount);
    }

    @Test
    void shouldReturnEmptyListWhenNoFilmsFound() {
        ResponseEntity<List<FilmResponseDto>> filmResponse = filmController
                .getPopularFilms(5, null, 1990);
        assertNotNull(filmResponse.getBody());
        assertEquals(HttpStatus.OK, filmResponse.getStatusCode());
        assertTrue(filmResponse.getBody().isEmpty());
    }

    @Test
    void shouldRejectZeroCount() {
        assertThrows(ValidationException.class, () -> filmController
                .getPopularFilms(0, null, null));
    }

    @Test
    void shouldRejectNegativeCount() {
        assertThrows(ValidationException.class, () -> filmController
                .getPopularFilms(-3, null, null));
    }

}
