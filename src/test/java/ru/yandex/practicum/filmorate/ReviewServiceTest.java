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
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.model.*;
import ru.yandex.practicum.filmorate.service.EventService;
import ru.yandex.practicum.filmorate.service.FilmService;
import ru.yandex.practicum.filmorate.service.ReviewService;
import ru.yandex.practicum.filmorate.service.UserService;
import ru.yandex.practicum.filmorate.storage.EventStorage;
import ru.yandex.practicum.filmorate.storage.FilmStorage;
import ru.yandex.practicum.filmorate.storage.ReviewStorage;
import ru.yandex.practicum.filmorate.storage.UserStorage;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;


@JdbcTest
@AutoConfigureTestDatabase
@Import({EventDbStorage.class, EventRowMapper.class, UserDbStorage.class, UserRowMapper.class, UserService.class,
        EventService.class, FilmService.class, FilmDbStorage.class, GenreDbStorage.class,
        MpaDbStorage.class, DirectorDbStorage.class, ReviewService.class, ReviewDbStorage.class, ReviewRowMapper.class})
class ReviewServiceTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EventStorage eventStorage;

    @Autowired
    private FilmStorage filmStorage;

    @Autowired
    private UserStorage userStorage;

    @Autowired
    private ReviewService reviewService;

    @Autowired
    private ReviewStorage reviewStorage;

    private Long userId;
    private Long filmId;

    @BeforeEach
    void setUp() {
        jdbcTemplate.execute("DELETE FROM users");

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

    }

    @Test
    void shouldCreateReview() {
        Review review = reviewService.createReview(userId, filmId,"Отличный фильм!", true);

        //create
        assertThat(review.getUserId()).isEqualTo(userId);
        assertThat(review.getFilmId()).isEqualTo(filmId);
        assertThat(review.getContent()).isEqualTo("Отличный фильм!");
        assertThat(review.getIsPositive()).isTrue();
        assertThat(review.getUseful()).isEqualTo(0);

        //feed
        List<Event> events = eventStorage.getFeedByUserId(userId);
        assertThat(events).hasSize(1);
        assertThat(events.getFirst().getEventType()).isEqualTo(EventType.REVIEW);
        assertThat(events.getFirst().getOperation()).isEqualTo(EventOperation.ADD);
    }

    @Test
    void shouldUpdateReview() {
        Review initialReview = reviewService.createReview(userId, filmId,"Старый текст",true);
        Long reviewId = initialReview.getId();

        ReviewRequestDto updateDto = new ReviewRequestDto();
        updateDto.setReviewId(reviewId);
        updateDto.setContent("Новый текст");
        updateDto.setIsPositive(false);

        //update Review
        ReviewResponseDto updatedReview = reviewService.updateReview(updateDto);

        //check
        assertThat(updatedReview.getContent()).isEqualTo("Новый текст");
        assertThat(updatedReview.getIsPositive()).isFalse();
    }

    @Test
    void shouldDeleteReview() {
        Review review = reviewService.createReview(userId, filmId,"Текст отзыва",true);
        Long reviewId = review.getId();

        //delete
        reviewService.deleteReview(reviewId);

        //check
        assertThatThrownBy(() -> reviewStorage.getReviewById(reviewId)).isInstanceOf(NotFoundException.class);

        //event
        List<Event> events = eventStorage.getFeedByUserId(userId);
        assertThat(events.get(1).getEventType()).isEqualTo(EventType.REVIEW);
        assertThat(events.get(1).getOperation()).isEqualTo(EventOperation.REMOVE);
    }
}