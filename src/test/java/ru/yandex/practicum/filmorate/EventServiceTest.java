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
import ru.yandex.practicum.filmorate.dao.mapper.UserRowMapper;
import ru.yandex.practicum.filmorate.dto.EventResponseDto;
import ru.yandex.practicum.filmorate.dto.FilmResponseDto;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.model.Event;
import ru.yandex.practicum.filmorate.model.EventOperation;
import ru.yandex.practicum.filmorate.model.EventType;
import ru.yandex.practicum.filmorate.model.Film;
import ru.yandex.practicum.filmorate.model.User;
import ru.yandex.practicum.filmorate.service.EventService;
import ru.yandex.practicum.filmorate.service.FilmService;
import ru.yandex.practicum.filmorate.storage.DirectorStorage;
import ru.yandex.practicum.filmorate.storage.EventStorage;
import ru.yandex.practicum.filmorate.storage.FilmStorage;
import ru.yandex.practicum.filmorate.storage.UserStorage;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;


@JdbcTest
@AutoConfigureTestDatabase
@Import({EventDbStorage.class, EventRowMapper.class, UserDbStorage.class, UserRowMapper.class,
        EventService.class, FilmService.class, FilmDbStorage.class, GenreDbStorage.class,
        MpaDbStorage.class, DirectorDbStorage.class})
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
    private MpaDbStorage mpaDbStorage;

    @Autowired
    private DirectorDbStorage directorDbStorage;

    @Autowired
    private GenreDbStorage genreDbStorage;

    @Autowired
    private FilmService filmService;

    private Long userId;
    private Long entityId;

    @BeforeEach
    void setUp() {
        jdbcTemplate.execute("DELETE FROM events");
        jdbcTemplate.execute("DELETE FROM users");
        jdbcTemplate.execute("DELETE FROM films");
        jdbcTemplate.execute("DELETE FROM directors");

        User testUser = new User();
        testUser.setEmail("test@test.ru");
        testUser.setLogin("test");
        testUser.setName("Test User");
        testUser.setBirthday(LocalDate.of(2000, 1, 1));

        userId = userStorage.createUser(testUser).getId();
        entityId = 1L;
    }

    @Test
    void shouldReturnEmptyListForUserWithoutEvents() {
        List<EventResponseDto> events = eventService.getFeedByUserId(userId);
        assertThat(events).isEmpty();
    }


    @Test
    void shouldThrowNotFoundExceptionForNonExistingUser() {
        assertThatThrownBy(() -> eventService.getFeedByUserId(777L))
                .isInstanceOf(NotFoundException.class);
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
        Film film = new Film();
        film.setName("Test Film");
        film.setReleaseDate(LocalDate.now());
        film.setDuration(120);
        Long filmId = filmStorage.addFilm(film).getId();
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