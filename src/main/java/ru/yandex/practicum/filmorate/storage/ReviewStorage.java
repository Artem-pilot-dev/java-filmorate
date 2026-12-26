package ru.yandex.practicum.filmorate.storage;

import ru.yandex.practicum.filmorate.model.Review;

import java.util.List;


public interface ReviewStorage {

    Review createReview(Review review);

    Review getReviewById(Long reviewId);

    Review updateReview(Review review);

    void deleteReviewById(Long id);

    List<Review> getReviewsByFilmId(Long filmId, int count);

    void addLikeDisLike(Long reviewId, Long userId, String voteType);

    void removeVoteAndAdjustUsefulByType(Long reviewId, Long userId, String voteType);

}