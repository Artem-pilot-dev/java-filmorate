package ru.yandex.practicum.filmorate.dao;

import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.filmorate.dao.mapper.ReviewRowMapper;
import ru.yandex.practicum.filmorate.exception.ValidationException;
import ru.yandex.practicum.filmorate.model.Review;
import ru.yandex.practicum.filmorate.storage.ReviewStorage;
import org.springframework.jdbc.core.JdbcTemplate;
import ru.yandex.practicum.filmorate.exception.NotFoundException;

import java.sql.PreparedStatement;
import java.util.List;


@Repository("reviewDbStorage")
public class ReviewDbStorage implements ReviewStorage {
    private final JdbcTemplate jdbc;
    private final ReviewRowMapper reviewRowMapper = new ReviewRowMapper();

    public ReviewDbStorage(JdbcTemplate jdbcTemplate) {
        this.jdbc = jdbcTemplate;
    }

    @Override
    public Review createReview(Review review) {
        String sql =
                "INSERT INTO reviews (user_id, film_id, content, is_positive, useful) " +
                        "VALUES (?, ?, ?, ?, ?) ";

        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(sql, new String[]{"ID"});
            statement.setLong(1, review.getUserId());
            statement.setLong(2, review.getFilmId());
            statement.setString(3, review.getContent());
            statement.setBoolean(4, review.getIsPositive());
            statement.setInt(5, review.getUseful());
            return statement;
        }, keyHolder);

        Number key = keyHolder.getKey();
        review.setId(key != null ? key.longValue() : null);
        return getReviewById(review.getId());
    }

    @Override
    public Review getReviewById(Long reviewId) {
        String sql =
                "SELECT id, user_id, film_id, content, is_positive, useful, review_time " +
                        "FROM reviews " +
                        "WHERE id = ? ";
        return jdbc.query(sql, reviewRowMapper, reviewId)
                .stream().findFirst()
                .orElseThrow(() -> new NotFoundException("Отзыв с ID " + reviewId + " не найден"));
    }

    @Override
    public Review updateReview(Review review) {
        String sql = "UPDATE reviews SET content = ?, is_positive = ? WHERE id = ?";
        if (review.getId() == null) {
            throw new ValidationException("ID пользователя не указан");
        }
        int rows = jdbc.update(sql, review.getContent(), review.getIsPositive(), review.getId());
        if (rows == 0) {
            throw new NotFoundException("Отзыв с ID " + review.getId() + " не найден");
        }
        return getReviewById(review.getId());
    }

    @Override
    public void deleteReviewById(Long id) {
        String sql = "DELETE FROM reviews WHERE id = ?";
        jdbc.update(sql, id);
    }

    @Override
    public List<Review> getReviewsByFilmId(Long filmId, int count) {
        if (filmId == null) {
            String sqlGetAllReviews = "SELECT * FROM reviews ORDER BY useful DESC LIMIT ?";
            return jdbc.query(sqlGetAllReviews, reviewRowMapper, count);
        }
        String sqlGetByIdReviews = "SELECT * FROM reviews WHERE film_id = ? ORDER BY useful DESC LIMIT ?";
        return jdbc.query(sqlGetByIdReviews, reviewRowMapper, filmId, count);
    }

    @Transactional
    @Override
    public void addLikeDisLike(Long reviewId, Long userId, String voteType) {
        lockReview(reviewId);

        String sql = """
                MERGE INTO reviews_votes (review_id, user_id, vote_type)
                KEY (review_id, user_id)
                VALUES (?, ?, ?)
                """;

        jdbc.update(sql, reviewId, userId, voteType);
        recalculateUseful(reviewId);
    }

    @Transactional
    @Override
    public void removeVoteAndAdjustUsefulByType(Long reviewId, Long userId, String expectedVoteType) {
        lockReview(reviewId);

        String sql = """
                DELETE FROM reviews_votes
                WHERE review_id = ?
                AND user_id = ?
                AND vote_type = ?
                """;

        int deleted = jdbc.update(sql, reviewId, userId, expectedVoteType);

        if (deleted > 0) {
            recalculateUseful(reviewId);
        }
    }

    private void lockReview(Long reviewId) {
        String sql = """
                SELECT id FROM reviews
                WHERE id = ?
                FOR UPDATE
                """;
        if (jdbc.queryForList(sql, Long.class, reviewId).isEmpty()) {
            throw new NotFoundException("Отзыв с ID " + reviewId + " не найден");
        }
    }

    private void recalculateUseful(Long reviewId) {
        String sql = """
                UPDATE reviews
                SET useful = (SELECT COALESCE(SUM(CASE WHEN vote_type = 'LIKE' THEN 1
                WHEN vote_type = 'DISLIKE' THEN -1 ELSE 0 END), 0) FROM reviews_votes
                WHERE review_id = ?)
                WHERE id = ?
                """;

        jdbc.update(sql, reviewId, reviewId);
    }
}