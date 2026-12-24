package ru.yandex.practicum.filmorate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import ru.yandex.practicum.filmorate.dao.*;
import ru.yandex.practicum.filmorate.dao.mapper.EventRowMapper;
import ru.yandex.practicum.filmorate.dao.mapper.ReviewRowMapper;
import ru.yandex.practicum.filmorate.dao.mapper.UserRowMapper;
import ru.yandex.practicum.filmorate.dto.*;
import ru.yandex.practicum.filmorate.model.*;
import ru.yandex.practicum.filmorate.service.EventService;
import ru.yandex.practicum.filmorate.service.FilmService;
import ru.yandex.practicum.filmorate.service.ReviewService;
import ru.yandex.practicum.filmorate.service.UserService;
import ru.yandex.practicum.filmorate.storage.EventStorage;
import ru.yandex.practicum.filmorate.storage.FilmStorage;
import ru.yandex.practicum.filmorate.storage.UserStorage;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;


@JdbcTest
@AutoConfigureTestDatabase
@Import({EventDbStorage.class, EventRowMapper.class, UserDbStorage.class, UserRowMapper.class, UserService.class,
        EventService.class, FilmService.class, FilmDbStorage.class, GenreDbStorage.class,MpaDbStorage.class,
        DirectorDbStorage.class, ReviewService.class, ReviewDbStorage.class, ReviewRowMapper.class})
class EventServiceTest {

    @Autowired
    private EventService eventService;

    @Autowired
    private EventStorage eventStorage;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private UserStorage userStorage;

    @Autowired
    private FilmStorage filmStorage;

    @Autowired
    private FilmService filmService;

    private Long userId;
    private Long entityId;
    private Long filmId;

    @BeforeEach
    void setUp() {
        jdbcTemplate.execute("DELETE FROM events");
        jdbcTemplate.execute("DELETE FROM users");
        jdbcTemplate.execute("DELETE FROM films");

        User testUser = new User();
        testUser.setEmail("test@test.ru");
        testUser.setLogin("test");
        testUser.setName("Test User");
        testUser.setBirthday(LocalDate.of(2000, 1, 1));
        userId = userStorage.createUser(testUser).getId();

        Film film = new Film();
        film.setName("Test Film");
        film.setReleaseDate(LocalDate.now());
        film.setDuration(120);
        this.filmId = filmStorage.addFilm(film).getId();
        entityId = 1L;
    }

    @Test
    void shouldAddNewEvent() {
        eventService.addEvent(userId, entityId, EventType.FRIEND, EventOperation.ADD);

        List<Event> events = eventStorage.getFeedByUserId(userId);
        assertThat(events).hasSize(1);

        Event event = events.getFirst();
        assertThat(event.getIdUser()).isEqualTo(userId);
        assertThat(event.getIdEntity()).isEqualTo(entityId);
        assertThat(event.getEventType()).isEqualTo(EventType.FRIEND);
        assertThat(event.getOperation()).isEqualTo(EventOperation.ADD);
    }

    @Test
    void shouldAddAndDeleteLike() {
        //Like=0
        assertThat(filmStorage.getFilmById(filmId).getLikes()).isEmpty();

        //add Like
        FilmResponseDto likedFilm = filmService.addLike(filmId, userId);
        assertThat(likedFilm.getLikes()).contains(userId);

        //delete Like
        FilmResponseDto unlikedFilm = filmService.removeLike(filmId, userId);
        assertThat(unlikedFilm.getLikes()).isEmpty();
    }
}