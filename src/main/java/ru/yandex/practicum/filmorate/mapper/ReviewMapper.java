package ru.yandex.practicum.filmorate.mapper;

import ru.yandex.practicum.filmorate.dto.ReviewRequestDto;
import ru.yandex.practicum.filmorate.dto.ReviewResponseDto;
import ru.yandex.practicum.filmorate.model.Review;


public class ReviewMapper {
    public static Review toReview(ReviewRequestDto dto) {
        Review review = new Review();
        review.setId(dto.getReviewId());
        review.setUserId(dto.getUserId());
        review.setFilmId(dto.getFilmId());
        review.setContent(dto.getContent());
        review.setIsPositive(dto.getIsPositive());
        review.setUseful(0);
        return review;
    }

    public static ReviewResponseDto toResponseDto(Review review) {
        ReviewResponseDto dto = new ReviewResponseDto();
        dto.setReviewId(review.getId());
        dto.setUserId(review.getUserId());
        dto.setFilmId(review.getFilmId());
        dto.setContent(review.getContent());
        dto.setIsPositive(review.getIsPositive());
        dto.setUseful(review.getUseful());
        if (review.getReviewTime() != null) {
            dto.setReviewTime(review.getReviewTime());
        }
        return dto;
    }
}