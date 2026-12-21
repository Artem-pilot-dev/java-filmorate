package ru.yandex.practicum.filmorate.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.filmorate.dto.LikeStatusDto;
import ru.yandex.practicum.filmorate.dto.ReviewRequestDto;
import ru.yandex.practicum.filmorate.dto.ReviewResponseDto;
import ru.yandex.practicum.filmorate.mapper.ReviewMapper;
import ru.yandex.practicum.filmorate.model.EventOperation;
import ru.yandex.practicum.filmorate.model.EventType;
import ru.yandex.practicum.filmorate.model.Review;
import ru.yandex.practicum.filmorate.storage.FilmStorage;
import ru.yandex.practicum.filmorate.storage.ReviewStorage;
import ru.yandex.practicum.filmorate.storage.UserStorage;
import java.util.List;


@Service
@Slf4j
public class ReviewService {
    private final ReviewStorage reviewStorage;
    private final UserStorage userStorage;
    private final FilmStorage filmStorage;
    private final EventService eventService;

    public ReviewService(ReviewStorage reviewStorage,
                         @Qualifier("userDbStorage") UserStorage userStorage,
                         @Qualifier("filmDbStorage") FilmStorage filmStorage) {
    public ReviewService(ReviewStorage reviewStorage, EventService eventService) {
        this.reviewStorage = reviewStorage;
        this.userStorage = userStorage;
        this.filmStorage = filmStorage;
        this.eventService = eventService;
    }

    public ReviewResponseDto getReviewById(Long reviewId) {
        Review review = reviewStorage.getReviewById(reviewId);
        return ReviewMapper.toResponseDto(review);
    }

    public Review createReview(Long userId, Long filmId, String content, Boolean isPositive) {
        //Check id
        userStorage.getUserById(userId);
        filmStorage.getFilmById(filmId);

        Review review = new Review();
        review.setUserId(userId);
        review.setFilmId(filmId);
        review.setContent(content);
        review.setIsPositive(isPositive);
        review.setUseful(0);
        review = reviewStorage.createReview(review);

        eventService.addEvent(userId, review.getId(), EventType.REVIEW, EventOperation.ADD);

        return review;
    }

    public ReviewResponseDto updateReview(ReviewRequestDto dto) {
        Review existingReview = reviewStorage.getReviewById(dto.getReviewId());
        existingReview.setContent(dto.getContent());
        existingReview.setIsPositive(dto.getIsPositive());
        Review updated = reviewStorage.updateReview(existingReview);
        eventService.addEvent(updated.getUserId(), updated.getId(), EventType.REVIEW, EventOperation.UPDATE);
        return ReviewMapper.toResponseDto(updated);
    }

    public void deleteReview(Long reviewId) {
        Review review = reviewStorage.getReviewById(reviewId);
        Long userId = review.getUserId();
        reviewStorage.deleteReviewById(reviewId);
        eventService.addEvent(userId, reviewId, EventType.REVIEW, EventOperation.REMOVE);
    }

    public List<ReviewResponseDto> getReviewsByFilmId(Long filmId, int count) {
        List<Review> reviews = reviewStorage.getReviewsByFilmId(filmId, count);
        return reviews.stream()
                .map(ReviewMapper::toResponseDto)
                .toList();
    }

    @Transactional
    public LikeStatusDto addLikeDisLike(Long reviewId, Long userId, String voteType) {
        //Check id
        userStorage.getUserById(userId);
        reviewStorage.getReviewById(reviewId);

        reviewStorage.addLikeDisLike(reviewId, userId, voteType);
        Review refreshed = reviewStorage.getReviewById(reviewId);
        log.info("After addLikeDisLike: reviewId={}, useful={}", reviewId, refreshed.getUseful());
        eventService.addEvent(userId, reviewId, EventType.LIKE, EventOperation.ADD);
        return new LikeStatusDto(refreshed.getId(), userId, refreshed.getUseful());
    }

    @Transactional
    public LikeStatusDto removeLike(Long reviewId, Long userId) {
        //Check id
        userStorage.getUserById(userId);
        reviewStorage.getReviewById(reviewId);
        reviewStorage.removeVoteAndAdjustUsefulByType(reviewId, userId, "LIKE");

        Review refreshed = reviewStorage.getReviewById(reviewId);
        eventService.addEvent(userId, reviewId, EventType.LIKE, EventOperation.REMOVE);
        return new LikeStatusDto(refreshed.getId(), userId, refreshed.getUseful());
    }

    @Transactional
    public LikeStatusDto removeDislike(Long reviewId, Long userId) {
        //Check id
        userStorage.getUserById(userId);
        reviewStorage.getReviewById(reviewId);

        reviewStorage.removeVoteAndAdjustUsefulByType(reviewId, userId, "DISLIKE");

        Review refreshed = reviewStorage.getReviewById(reviewId);
        eventService.addEvent(userId, reviewId, EventType.LIKE, EventOperation.REMOVE);
        return new LikeStatusDto(refreshed.getId(), userId, refreshed.getUseful());
    }
}