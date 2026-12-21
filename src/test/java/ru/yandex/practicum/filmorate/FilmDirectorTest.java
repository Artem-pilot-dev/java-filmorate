package ru.yandex.practicum.filmorate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import ru.yandex.practicum.filmorate.controller.FilmController;
import ru.yandex.practicum.filmorate.dao.DirectorDbStorage;
import ru.yandex.practicum.filmorate.dao.FilmDbStorage;
import ru.yandex.practicum.filmorate.dao.GenreDbStorage;
import ru.yandex.practicum.filmorate.dao.MpaDbStorage;
import ru.yandex.practicum.filmorate.dao.UserDbStorage;
import ru.yandex.practicum.filmorate.dto.DirectorRequestDto;
import ru.yandex.practicum.filmorate.dto.DirectorResponseDto;
import ru.yandex.practicum.filmorate.dto.FilmRequestDto;
import ru.yandex.practicum.filmorate.dto.FilmResponseDto;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.exception.ValidationException;
import ru.yandex.practicum.filmorate.service.FilmService;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

@JdbcTest
@Import({
        FilmController.class,
        FilmService.class,
        FilmDbStorage.class,
        UserDbStorage.class,
        GenreDbStorage.class,
        MpaDbStorage.class,
        DirectorDbStorage.class
})
class FilmDirectorTest {

    @Autowired
    private FilmController controller;

    @Autowired
    private JdbcTemplate jdbc;

    private static final Long FIRST_DIRECTOR_ID = 101L;
    private static final Long SECOND_DIRECTOR_ID = 102L;
    private static final Long THIRD_DIRECTOR_ID = 103L;
    private static final Long UNKNOWN_DIRECTOR_ID = 999L;
    private static final String TEST_DIRECTOR_NAME_ONE = "Кристофер Нолан";
    private static final String TEST_DIRECTOR_NAME_TWO = "Стивен Спилберг";
    private static final String TEST_DIRECTOR_NAME_THREE = "Джеймс Кэмерон";
    private static final String TEST_NAME_FILM = "Интерстеллар";
    private static final String TEST_NAME_FILM_UPDATE = "Человек паук";
    private static final String TEST_DIRECTOR_FILM_UNKNOWN = "Неизвестный режиссер фильма";
    private static final String TEST_NAME_FILM_2020 = "Омерзительная восьмерка";
    private static final String TEST_NAME_FILM_2000 = "Гладиатор";
    private static final String TEST_NAME_FILM_2010 = "Начало";
    private static final String TEST_NAME_FILM_1990 = "Один Дома";

    @BeforeEach
    void setUp() {
        jdbc.update("INSERT INTO directors (id, name) VALUES (?, ?)",
                FIRST_DIRECTOR_ID, TEST_DIRECTOR_NAME_ONE);

        jdbc.update("INSERT INTO directors (id, name) VALUES (?, ?)",
                SECOND_DIRECTOR_ID, TEST_DIRECTOR_NAME_TWO
        );

        jdbc.update(
                "INSERT INTO directors (id, name) VALUES (?, ?)",
                THIRD_DIRECTOR_ID, TEST_DIRECTOR_NAME_THREE
        );
    }

    @Test
    void shouldAddFilmWithDirectors() {
        FilmRequestDto dto = createFilmDto(
                TEST_NAME_FILM, 2020, FIRST_DIRECTOR_ID, SECOND_DIRECTOR_ID);
        FilmResponseDto response = controller.addFilm(dto).getBody();

        assertNotNull(response);
        assertNotNull(response.getId());
        assertEquals(2, response.getDirectors().size());

        Set<Long> directorIds = response.getDirectors().stream()
                .map(DirectorResponseDto::getId)
                .collect(Collectors.toSet());

        Set<String> directorNames = response.getDirectors().stream()
                .map(DirectorResponseDto::getName)
                .collect(Collectors.toSet());

        assertEquals(Set.of(FIRST_DIRECTOR_ID, SECOND_DIRECTOR_ID), directorIds);
        assertEquals(Set.of(TEST_DIRECTOR_NAME_ONE, TEST_DIRECTOR_NAME_TWO), directorNames);
        assertEquals(2, countFilmDirectors(response.getId()));
    }

    @Test
    void shouldGetFilmWithDirectors() {
        FilmResponseDto createdFilm = controller.addFilm(
                createFilmDto(TEST_NAME_FILM, 2020, FIRST_DIRECTOR_ID)).getBody();

        assertNotNull(createdFilm);

        FilmResponseDto response = controller.getFilmById(createdFilm.getId()).getBody();

        assertNotNull(response);
        assertEquals(createdFilm.getId(), response.getId());
        assertEquals(1, response.getDirectors().size());
        assertEquals(FIRST_DIRECTOR_ID, response.getDirectors().getFirst().getId());
        assertEquals(TEST_DIRECTOR_NAME_ONE, response.getDirectors().getFirst().getName());
    }

    @Test
    void shouldUpdateFilmDirectors() {
        FilmResponseDto createdFilm = controller
                .addFilm(createFilmDto(TEST_NAME_FILM, 2020, FIRST_DIRECTOR_ID)).getBody();

        assertNotNull(createdFilm);

        FilmRequestDto updateDto = createFilmDto(TEST_NAME_FILM_UPDATE,
                2021, SECOND_DIRECTOR_ID, THIRD_DIRECTOR_ID);
        updateDto.setId(createdFilm.getId());
        FilmResponseDto response = controller.updateFilm(updateDto).getBody();

        assertNotNull(response);
        assertEquals(createdFilm.getId(), response.getId());
        assertEquals(2, response.getDirectors().size());

        Set<Long> directorIds = response.getDirectors().stream()
                .map(DirectorResponseDto::getId)
                .collect(Collectors.toSet());

        assertEquals(Set.of(SECOND_DIRECTOR_ID, THIRD_DIRECTOR_ID), directorIds);
        assertEquals(2, countFilmDirectors(response.getId()));

        Integer oldDirectorCount = jdbc.queryForObject(
                """
                        SELECT COUNT(*)
                        FROM film_directors
                        WHERE id_film = ? AND id_director = ?
                        """,
                Integer.class, response.getId(), FIRST_DIRECTOR_ID);
        assertEquals(0, oldDirectorCount);
    }

    @Test
    void shouldRemoveAllDirectorsFromFilm() {
        FilmResponseDto createdFilm = controller.addFilm(
                createFilmDto(TEST_NAME_FILM, 2020, FIRST_DIRECTOR_ID, SECOND_DIRECTOR_ID)).getBody();

        assertNotNull(createdFilm);
        FilmRequestDto updateDto = createFilmDto(TEST_NAME_FILM_UPDATE, 2020);
        updateDto.setId(createdFilm.getId());
        FilmResponseDto response = controller.updateFilm(updateDto).getBody();

        assertNotNull(response);
        assertTrue(response.getDirectors().isEmpty());
        assertEquals(0, countFilmDirectors(response.getId()));
    }

    @Test
    void shouldRejectFilmWithUnknownDirector() {
        FilmRequestDto dto = createFilmDto(TEST_DIRECTOR_FILM_UNKNOWN, 2020, UNKNOWN_DIRECTOR_ID);
        Integer countBefore = jdbc.queryForObject("SELECT COUNT(*) FROM films", Integer.class);

        assertThrows(NotFoundException.class, () -> controller.addFilm(dto));

        Integer countAfter = jdbc.queryForObject("SELECT COUNT(*) FROM films", Integer.class);

        assertEquals(countBefore, countAfter);
    }

    @Test
    void shouldRejectUpdateWithUnknownDirector() {
        FilmResponseDto createdFilm = controller
                .addFilm(createFilmDto(TEST_NAME_FILM, 2020, FIRST_DIRECTOR_ID)).getBody();

        assertNotNull(createdFilm);

        FilmRequestDto updateDto = createFilmDto(TEST_NAME_FILM_UPDATE, 2021, UNKNOWN_DIRECTOR_ID);
        updateDto.setId(createdFilm.getId());

        assertThrows(NotFoundException.class, () -> controller.updateFilm(updateDto));

        FilmResponseDto savedFilm = controller.getFilmById(createdFilm.getId()).getBody();

        assertNotNull(savedFilm);
        assertEquals(TEST_NAME_FILM, savedFilm.getName());
        assertEquals(1, savedFilm.getDirectors().size());
        assertEquals(FIRST_DIRECTOR_ID, savedFilm.getDirectors().getFirst().getId());
        assertEquals(1, countFilmDirectors(createdFilm.getId()));
    }

    @Test
    void shouldGetFilmsByDirectorSortedByYear() {
        controller.addFilm(createFilmDto(TEST_NAME_FILM_2020, 2020, FIRST_DIRECTOR_ID));
        controller.addFilm(createFilmDto(TEST_NAME_FILM_2000, 2000, FIRST_DIRECTOR_ID));
        controller.addFilm(createFilmDto(TEST_NAME_FILM_2010, 2010, FIRST_DIRECTOR_ID));
        controller.addFilm(createFilmDto(TEST_NAME_FILM_1990, 1990, SECOND_DIRECTOR_ID));

        List<FilmResponseDto> films = controller.getFilmsByDirector(FIRST_DIRECTOR_ID, "year").getBody();

        assertNotNull(films);
        assertEquals(3, films.size());

        List<String> filmNames = films.stream()
                .map(FilmResponseDto::getName).toList();

        assertEquals(List.of(TEST_NAME_FILM_2000, TEST_NAME_FILM_2010, TEST_NAME_FILM_2020), filmNames);
    }

    @Test
    void shouldGetFilmsByDirectorSortedByLikes() {
        FilmResponseDto firstFilm = controller
                .addFilm(createFilmDto(TEST_NAME_FILM_2000, 2020, FIRST_DIRECTOR_ID)).getBody();

        FilmResponseDto secondFilm = controller
                .addFilm(createFilmDto(TEST_NAME_FILM_2010, 2010, FIRST_DIRECTOR_ID)).getBody();

        controller.addFilm(createFilmDto(TEST_NAME_FILM_2000, 2000, FIRST_DIRECTOR_ID));

        controller.addFilm(createFilmDto(TEST_NAME_FILM_1990, 1990, SECOND_DIRECTOR_ID));

        assertNotNull(firstFilm);
        assertNotNull(secondFilm);

        createUser(201L);
        createUser(202L);

        jdbc.update("INSERT INTO film_likes (id_film, id_user) VALUES (?, ?)",
                firstFilm.getId(), 201L);

        jdbc.update("INSERT INTO film_likes (id_film, id_user) VALUES (?, ?)",
                secondFilm.getId(), 201L);

        jdbc.update("INSERT INTO film_likes (id_film, id_user) VALUES (?, ?)",
                secondFilm.getId(), 202L);

        List<FilmResponseDto> films = controller
                .getFilmsByDirector(FIRST_DIRECTOR_ID, "likes").getBody();

        assertNotNull(films);
        assertEquals(3, films.size());

        List<String> filmNames = films.stream()
                .map(FilmResponseDto::getName).toList();

        assertEquals(List.of(TEST_NAME_FILM_2010, TEST_NAME_FILM_2000, TEST_NAME_FILM_2000), filmNames);

        assertEquals(2, films.get(0).getLikes().size());
        assertEquals(1, films.get(1).getLikes().size());
        assertEquals(0, films.get(2).getLikes().size());
    }

    @Test
    void shouldReturnEmptyListForDirectorWithoutFilms() {
        List<FilmResponseDto> films = controller
                .getFilmsByDirector(FIRST_DIRECTOR_ID, "year").getBody();

        assertNotNull(films);
        assertTrue(films.isEmpty());
    }

    @Test
    void shouldRejectUnknownDirector() {
        assertThrows(NotFoundException.class, () -> controller
                .getFilmsByDirector(UNKNOWN_DIRECTOR_ID, "year"));
    }

    @Test
    void shouldRejectInvalidSortBy() {
        assertThrows(ValidationException.class,
                () -> controller.getFilmsByDirector(FIRST_DIRECTOR_ID, "unknown"));
    }

    private FilmRequestDto createFilmDto(String name, int year, Long... directorIds) {
        FilmRequestDto dto = new FilmRequestDto();

        dto.setName(name);
        dto.setDescription("Тестовое описание");
        dto.setReleaseDate(LocalDate.of(year, 1, 1));
        dto.setDuration(120);

        List<DirectorRequestDto> directors = List.of(directorIds).stream().map(id -> {
            DirectorRequestDto director = new DirectorRequestDto();
            director.setId(id);
            return director;
        }).toList();

        dto.setDirectors(directors);
        return dto;
    }

    private int countFilmDirectors(Long filmId) {
        return Objects.requireNonNull(jdbc.queryForObject(
                "SELECT COUNT(*) FROM film_directors WHERE id_film = ?", Integer.class, filmId));
    }

    private void createUser(Long id) {
        jdbc.update(
                """
                        INSERT INTO users (id, email, login, name, birthday)
                        VALUES (?, ?, ?, ?, ?)
                        """, id, "user" + id + "@mail.ru", "user" + id, "Test user",
                LocalDate.of(1990, 1, 1)
        );
    }

    @Test
    void shouldGetCommonFilmsWithDirectors() {
        Long userId = 201L;
        Long friendId = 202L;

        createUser(userId);
        createUser(friendId);

        FilmResponseDto createdFilm = controller
                .addFilm(createFilmDto(TEST_NAME_FILM, 2020, FIRST_DIRECTOR_ID)).getBody();

        assertNotNull(createdFilm);

        String sql = """
                INSERT INTO film_likes (id_film, id_user)
                VALUES (?, ?)
                """;

        jdbc.update(sql, createdFilm.getId(), userId);
        jdbc.update(sql, createdFilm.getId(), friendId);

        List<FilmResponseDto> commonFilms = controller.getCommonFilms(userId, friendId).getBody();

        assertNotNull(commonFilms);
        assertEquals(1, commonFilms.size());

        FilmResponseDto commonFilm = commonFilms.getFirst();

        assertEquals(createdFilm.getId(), commonFilm.getId());
        assertEquals(1, commonFilm.getDirectors().size());
        assertEquals(FIRST_DIRECTOR_ID, commonFilm.getDirectors().getFirst().getId());
        assertEquals(TEST_DIRECTOR_NAME_ONE, commonFilm.getDirectors().getFirst().getName());
    }
}