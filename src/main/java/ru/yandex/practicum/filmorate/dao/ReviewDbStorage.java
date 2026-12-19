package ru.yandex.practicum.filmorate.dao;

import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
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
        String sql = "UPDATE reviews SET content = ?, is_positive = ?, useful = ? WHERE id = ?";
        if (review.getId() == null) {
            throw new ValidationException("ID пользователя не указан");
        }
        int rows = jdbc.update(sql, review.getContent(), review.getIsPositive(), review.getUseful(), review.getId());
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
        String  sqlGetReviews = "SELECT * FROM reviews WHERE film_id = ? ORDER BY review_time DESC LIMIT ?";
        return jdbc.query(sqlGetReviews, reviewRowMapper, filmId, count);
    }

    @Override
    public void addLikeDisLike(Long reviewId, Long userId, String voteType) {
        String sqlInsertVote =
                "MERGE INTO reviews_votes (review_id, user_id, vote_type) " +
                "KEY (review_id, user_id) " +
                "VALUES (?, ?, ?)";
        jdbc.update(sqlInsertVote, reviewId, userId, voteType);

        int number = voteType.equals("LIKE") ? 1 : -1;
        String sqlUpdateVote = "UPDATE reviews SET useful = useful + ? WHERE id = ?";
        jdbc.update(sqlUpdateVote, number, reviewId);
    }

    @Override
    public void removeVoteAndAdjustUsefulByType(Long reviewId, Long userId, String expectedVoteType) {
        String sqlSelect = "SELECT vote_type FROM reviews_votes WHERE review_id = ? AND user_id = ?";
        List<String> votes = jdbc.queryForList(sqlSelect, String.class, reviewId, userId);

        if (votes.isEmpty())
            return;

        String currentVoteType = votes.getFirst();
        if (!currentVoteType.equals(expectedVoteType))
            return;

        String sqlDelete = "DELETE FROM reviews_votes WHERE review_id = ? AND user_id = ?";
        jdbc.update(sqlDelete, reviewId, userId);

        int number = currentVoteType.equals("LIKE") ? -1 : 1;
        String sqlUpdate = "UPDATE reviews SET useful = useful + ? WHERE id = ?";
        jdbc.update(sqlUpdate, number, reviewId);
    }
}