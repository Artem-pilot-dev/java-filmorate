package ru.yandex.practicum.filmorate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import ru.yandex.practicum.filmorate.dao.ReviewDbStorage;
import ru.yandex.practicum.filmorate.dao.mapper.ReviewRowMapper;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.model.Review;
import ru.yandex.practicum.filmorate.storage.ReviewStorage;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.*;


@JdbcTest
@AutoConfigureTestDatabase
@Import({ReviewDbStorage.class, ReviewRowMapper.class})
class ReviewDbStorageTest {

    @Autowired
    private ReviewStorage reviewStorage;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final Long userId = 1L;
    private final Long filmId = 1L;

    @BeforeEach
    void startStep() {
        jdbcTemplate.update(
        //User
        "INSERT INTO users (id, email, login, name, birthday) VALUES (?, ?, ?, ?, ?)",
        1L, "test@test.ru", "testlogin", "Test Name", LocalDate.of(1988, 1, 1)
        );
        jdbcTemplate.update(
        "INSERT INTO users (id, email, login, name, birthday) VALUES (?, ?, ?, ?, ?)",
        2L, "test2@test2.ru", "testlogin2", "Test Name2", LocalDate.of(1982, 2, 2)
        );
        jdbcTemplate.update(
        "INSERT INTO users (id, email, login, name, birthday) VALUES (?, ?, ?, ?, ?)",
        3L, "test3@test3.ru", "testlogin3", "Test Name3", LocalDate.of(1983, 3, 3)
        );
        //Film
        jdbcTemplate.update(
        "INSERT INTO films (id, name, description, release_date, duration) VALUES (?, ?, ?, ?, ?)",
        filmId, "Test Film", "Description of test film", LocalDate.of(2020, 1, 1), 90);

        List<Review> reviews = reviewStorage.getReviewsByFilmId(filmId, 100);
        for (Review review : reviews) {
            reviewStorage.deleteReviewById(review.getId());
        }
    }

    @Test
    void mustCreateAndReturnReviewWithId() {
        Review review = new Review();
        review.setUserId(userId);
        review.setFilmId(filmId);
        review.setContent("Отличный фильм!");
        review.setIsPositive(true);
        review.setUseful(0);

        Review saved = reviewStorage.createReview(review);

        assertThat(saved).isNotNull();
        assertThat(saved.getId()).isNotNull();
        assertThat(saved.getContent()).isEqualTo("Отличный фильм!");
        assertThat(saved.getIsPositive()).isTrue();
        assertThat(saved.getUseful()).isEqualTo(0);
    }

    @Test
    void mustReturnReviewById() {
        Review review = createTestReview("Первый отзыв", true);
        Review found = reviewStorage.getReviewById(review.getId());

        assertThat(found).isNotNull();
        assertThat(found.getId()).isEqualTo(review.getId());
        assertThat(found.getContent()).isEqualTo("Первый отзыв");
    }

    @Test
    void mustThrowNotFoundExceptionWhenReviewDoesNotExist() {
        assertThrows(NotFoundException.class, () -> reviewStorage.getReviewById(-1L));
    }

    @Test
    void mustUpdateReview() {
        Review review = createTestReview("Старый текст", true);

        review.setContent("Новый текст");
        review.setIsPositive(false);

        Review updated = reviewStorage.updateReview(review);

        assertThat(updated.getContent()).isEqualTo("Новый текст");
        assertThat(updated.getIsPositive()).isFalse();
        assertThat(updated.getId()).isEqualTo(review.getId());
    }

    @Test
    void mustThrowNotFoundExceptionWhenUpdatingNonExistingReview() {
        Review nonExisting = new Review();
        nonExisting.setId(-1L);
        nonExisting.setContent("Текст");
        nonExisting.setIsPositive(true);

        assertThrows(NotFoundException.class, () -> reviewStorage.updateReview(nonExisting));
    }

    @Test
    void mustDeleteReviewById() {
        Review review = createTestReview("Для удаления", true);
        Long id = review.getId();

        reviewStorage.deleteReviewById(id);

        assertThrows(NotFoundException.class, () -> reviewStorage.getReviewById(id));
    }

    @Test
    void mustGetReviewsByFilmIdWithLimit() {
        createTestReview("Отзыв 1", true);
        createTestReview("Отзыв 2", false);
        createTestReview("Отзыв 3", true);

        List<Review> list = reviewStorage.getReviewsByFilmId(filmId, 2);
        assertThat(list).hasSize(2);
    }

    @Test
    void mustAddLikeAndAdjustUseful() {
        Review review = createTestReview("С лайками", true);
        Long reviewId = review.getId();
        Long voterId = 2L;

        reviewStorage.addLikeDisLike(reviewId, voterId, "LIKE");

        Review refreshed = reviewStorage.getReviewById(reviewId);
        assertThat(refreshed.getUseful()).isEqualTo(1);
    }

    @Test
    void mustAddDislikeAndAdjustUseful() {
        Review review = createTestReview("С дизлайками", true);
        Long reviewId = review.getId();
        Long voterId = 2L;

        reviewStorage.addLikeDisLike(reviewId, voterId, "DISLIKE");

        Review refreshed = reviewStorage.getReviewById(reviewId);
        assertThat(refreshed.getUseful()).isEqualTo(-1);
    }

    @Test
    void mustRemoveLikeAndAdjustUseful() {
        Review review = createTestReview("Удаление лайка", true);
        Long reviewId = review.getId();
        Long voterId = 2L;

        reviewStorage.addLikeDisLike(reviewId, voterId, "LIKE");
        Review afterLike = reviewStorage.getReviewById(reviewId);
        assertThat(afterLike.getUseful()).isEqualTo(1);

        reviewStorage.removeVoteAndAdjustUsefulByType(reviewId, voterId, "LIKE");
        Review afterRemove = reviewStorage.getReviewById(reviewId);
        assertThat(afterRemove.getUseful()).isEqualTo(0);
    }

    @Test
    void mustRemoveDislikeAndAdjustUseful() {
        Review review = createTestReview("Удаление дизлайка", true);
        Long reviewId = review.getId();
        Long voterId = 2L;

        reviewStorage.addLikeDisLike(reviewId, voterId, "DISLIKE");
        Review afterDislike = reviewStorage.getReviewById(reviewId);
        assertThat(afterDislike.getUseful()).isEqualTo(-1);

        reviewStorage.removeVoteAndAdjustUsefulByType(reviewId, voterId, "DISLIKE");
        Review afterRemove = reviewStorage.getReviewById(reviewId);
        assertThat(afterRemove.getUseful()).isEqualTo(0);
    }

    @Test
    void mustDoNothingWhenRemovingNonExistingVote() {
        Review review = createTestReview("Без голосов", true);
        Long reviewId = review.getId();
        Long nonVoterId = 1000L;

        reviewStorage.removeVoteAndAdjustUsefulByType(reviewId, nonVoterId, "LIKE");

        Review current = reviewStorage.getReviewById(reviewId);
        assertThat(current.getUseful()).isEqualTo(0);
    }

    @Test
    void mustCorrecUsefulForOneUser() {
        Review review = createTestReview("Тест", true);
        Long reviewId = review.getId();
        Long userId = 2L;

        //лайк+1
        reviewStorage.addLikeDisLike(reviewId, userId, "LIKE");
        Review firstLike = reviewStorage.getReviewById(reviewId);
        assertThat(firstLike.getUseful()).isEqualTo(1);

        //дизлайк-1
        reviewStorage.addLikeDisLike(reviewId, userId, "DISLIKE");
        Review firstDislike = reviewStorage.getReviewById(reviewId);
        assertThat(firstDislike.getUseful()).isEqualTo(-1);
    }

    @Test
    void mustCorrectChangeUsefulAfterLikeDislikeRemove() {
        Review review = createTestReview("Тест", true);
        Long reviewId = review.getId();
        Long userId = 2L;

        //лайк+1
        reviewStorage.addLikeDisLike(reviewId, userId, "LIKE");
        Review firstLike = reviewStorage.getReviewById(reviewId);
        assertThat(firstLike.getUseful()).isEqualTo(1);

        //дизлайк-1
        reviewStorage.addLikeDisLike(reviewId, userId, "DISLIKE");
        Review secondDisLike = reviewStorage.getReviewById(reviewId);
        assertThat(secondDisLike.getUseful()).isEqualTo(-1);

        //delete vote
        reviewStorage.removeVoteAndAdjustUsefulByType(reviewId, userId, "DISLIKE");
        Review thirdRemove = reviewStorage.getReviewById(reviewId);
        assertThat(thirdRemove.getUseful()).isEqualTo(0);
    }

    @Test
    void mustCorrectUsefulForMultipleUsers() {
        Review review = createTestReview("Ntcn", true);
        Long reviewId = review.getId();

        reviewStorage.addLikeDisLike(reviewId, 1L, "LIKE");
        Review firstLike = reviewStorage.getReviewById(reviewId);
        assertThat(firstLike.getUseful()).isEqualTo(1);

        reviewStorage.addLikeDisLike(reviewId, 2L, "LIKE");
        Review secondLike = reviewStorage.getReviewById(reviewId);
        assertThat(secondLike.getUseful()).isEqualTo(2);

        reviewStorage.addLikeDisLike(reviewId, 3L, "DISLIKE");
        Review thirdDislike = reviewStorage.getReviewById(reviewId);
        assertThat(thirdDislike.getUseful()).isEqualTo(1);
    }

    private Review createTestReview(String content, boolean isPositive) {
        Review r = new Review();
        r.setUserId(userId);
        r.setFilmId(filmId);
        r.setContent(content);
        r.setIsPositive(isPositive);
        r.setUseful(0);
        return reviewStorage.createReview(r);
    }
}