package ru.yandex.practicum.filmorate.dao;

import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import ru.yandex.practicum.filmorate.dao.mapper.ReviewRowMapper;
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
        String SQL_SAVE_REVIEW =
                "INSERT INTO reviews (user_id, film_id, content, is_positive, useful) " +
                "VALUES (?, ?, ?, ?, ?) ";

        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(SQL_SAVE_REVIEW, new String[]{"ID"});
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
        String SQL_GET_REVIEW =
                "SELECT id, user_id, film_id, content, is_positive, useful, review_time " +
                "FROM reviews " +
                "WHERE id = ? ";
        return jdbc.query(SQL_GET_REVIEW, reviewRowMapper, reviewId)
                .stream().findFirst()
                .orElseThrow(() -> new NotFoundException("Отзыв с ID " + reviewId + " не найден"));
    }

    @Override
    public Review updateReview(Review review) {
        String SQL_UPDATE_REVIEW = "UPDATE reviews SET content = ?, is_positive = ? WHERE id = ?";
        int rows = jdbc.update(SQL_UPDATE_REVIEW, review.getContent(), review.getIsPositive(), review.getId());
        if (rows == 0) {
            throw new NotFoundException("Отзыв с ID " + review.getId() + " не найден");
        }
        return getReviewById(review.getId());
    }

    @Override
    public void deleteReviewById(Long id) {
        String SQL_DELETE_REVIEW = "DELETE FROM reviews WHERE id = ?";
        jdbc.update(SQL_DELETE_REVIEW, id);
    }

    @Override
    public List<Review> getReviewsByFilmId(Long filmId, int count) {
        String  SQL_GET_REVIEWS = "SELECT * FROM reviews WHERE film_id = ? ORDER BY review_time DESC LIMIT ?";
        return jdbc.query(SQL_GET_REVIEWS, reviewRowMapper, filmId, count);
    }

    @Override
    public void addLikeDisLike(Long reviewId, Long userId, String voteType) {
        String SQL_INSERT_VOTE =
                "MERGE INTO reviews_votes (review_id, user_id, vote_type) " +
                "KEY (review_id, user_id) " +
                "VALUES (?, ?, ?)";
        jdbc.update(SQL_INSERT_VOTE, reviewId, userId, voteType);

        int number = voteType.equals("LIKE") ? 1 : -1;
        String SQL_ADD_LIKE_DISLIKE = "UPDATE reviews SET useful = useful + ? WHERE id = ?";
        jdbc.update(SQL_ADD_LIKE_DISLIKE, number, reviewId);
    }

    @Override
    public void removeVoteAndAdjustUsefulByType(Long reviewId, Long userId, String expectedVoteType) {
        String SELECT_VOTE = "SELECT vote_type FROM reviews_votes WHERE review_id = ? AND user_id = ?";
        List<String> votes = jdbc.queryForList(SELECT_VOTE, String.class, reviewId, userId);

        if (votes.isEmpty())
            return;

        String currentVoteType = votes.getFirst();
        if (!currentVoteType.equals(expectedVoteType))
            return;

        String DELETE_VOTE = "DELETE FROM reviews_votes WHERE review_id = ? AND user_id = ?";
        jdbc.update(DELETE_VOTE, reviewId, userId);

        int number = currentVoteType.equals("LIKE") ? -1 : 1;
        String UPDATE_VOTE = "UPDATE reviews SET useful = useful + ? WHERE id = ?";
        jdbc.update(UPDATE_VOTE, number, reviewId);
    }
}