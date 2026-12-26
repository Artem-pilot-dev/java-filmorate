package ru.yandex.practicum.filmorate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import ru.yandex.practicum.filmorate.controller.RecommendationController;
import ru.yandex.practicum.filmorate.dao.DirectorDbStorage;
import ru.yandex.practicum.filmorate.dao.EventDbStorage;
import ru.yandex.practicum.filmorate.dao.FilmDbStorage;
import ru.yandex.practicum.filmorate.dao.GenreDbStorage;
import ru.yandex.practicum.filmorate.dao.MpaDbStorage;
import ru.yandex.practicum.filmorate.dao.UserDbStorage;
import ru.yandex.practicum.filmorate.dto.FilmResponseDto;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.service.EventService;
import ru.yandex.practicum.filmorate.service.FilmService;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@JdbcTest
@Import({
        RecommendationController.class,
        FilmService.class,
        FilmDbStorage.class,
        UserDbStorage.class,
        GenreDbStorage.class,
        MpaDbStorage.class,
        DirectorDbStorage.class,
        EventDbStorage.class,
        EventService.class
})
class RecommendationTest {

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private RecommendationController controller;

    @BeforeEach
    void setUp() {
        insertUser(101L);
        insertUser(102L);
        insertUser(103L);

        insertFilm(101L);
        insertFilm(102L);
        insertFilm(103L);
        insertFilm(104L);
        insertFilm(105L);
    }

    @Test
    void shouldReturnEmptyListWhenUserHasNoLikes() {
        insertLike(101L, 102L);

        assertTrue(getRecommendationIds(101L).isEmpty());
    }

    @Test
    void shouldReturnEmptyListWhenNoCommonLikes() {
        insertLike(101L, 101L);
        insertLike(102L, 102L);

        assertTrue(getRecommendationIds(101L).isEmpty());
    }

    @Test
    void shouldReturnEmptyListWhenLikesAreIdentical() {
        insertLike(101L, 101L);
        insertLike(101L, 102L);

        assertTrue(getRecommendationIds(101L).isEmpty());
    }

    @Test
    void shouldRecommendFilmsFromMostSimilarUser() {
        insertLike(101L, 101L);
        insertLike(102L, 101L);

        insertLike(101L, 102L);
        insertLike(102L, 102L);
        insertLike(103L, 102L);
        insertLike(104L, 102L);

        insertLike(101L, 103L);
        insertLike(105L, 103L);

        assertEquals(
                List.of(103L, 104L),
                getRecommendationIds(101L));
    }

    @Test
    void shouldChooseUserWithLowerIdWhenCommonLikesAreEqual() {
        insertLike(101L, 101L);

        insertLike(101L, 102L);
        insertLike(103L, 102L);

        insertLike(101L, 103L);
        insertLike(105L, 103L);

        assertEquals(
                List.of(103L),
                getRecommendationIds(101L));
    }

    @Test
    void shouldRejectUnknownUser() {
        assertThrows(NotFoundException.class, () -> controller.getRecommendations(999L));
    }

    private List<Long> getRecommendationIds(Long userId) {
        ResponseEntity<List<FilmResponseDto>> response =
                controller.getRecommendations(userId);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());

        return response.getBody().stream().map(FilmResponseDto::getId).toList();
    }

    private void insertUser(Long id) {
        jdbc.update("""
                INSERT INTO users (id, login, email)
                VALUES (?, ?, ?)
                """, id, "user" + id, "user" + id + "@example.com");
    }

    private void insertFilm(Long id) {
        jdbc.update("""
                INSERT INTO films (id, name, duration)
                VALUES (?, ?, ?)
                """, id, "Film " + id, 100);
    }

    private void insertLike(Long filmId, Long userId) {
        jdbc.update("""
                INSERT INTO film_likes (id_film, id_user)
                VALUES (?, ?)
                """, filmId, userId);
    }
}