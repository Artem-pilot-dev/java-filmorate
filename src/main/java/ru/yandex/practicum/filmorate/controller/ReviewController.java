package ru.yandex.practicum.filmorate.controller;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import ru.yandex.practicum.filmorate.dto.LikeStatusDto;
import ru.yandex.practicum.filmorate.dto.ReviewRequestDto;
import ru.yandex.practicum.filmorate.dto.ReviewResponseDto;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.mapper.ReviewMapper;
import ru.yandex.practicum.filmorate.model.Review;
import ru.yandex.practicum.filmorate.service.ReviewService;
import java.util.List;


@RestController
@RequestMapping("/reviews")
public class ReviewController {
    private final ReviewService reviewService;

    public ReviewController(ReviewService reviewService) {
        this.reviewService = reviewService;
    }

    @GetMapping("/{id}")
    public ResponseEntity<ReviewResponseDto> getReview(@PathVariable Long id) {
        if (id == null)
            throw new NotFoundException("Пользователь с id=" + id + " не найден");
        return ResponseEntity.ok(reviewService.getReviewById(id));
    }

    @GetMapping
    public ResponseEntity<List<ReviewResponseDto>> getReviews(
            @RequestParam(required = false) Long filmId, @RequestParam(defaultValue = "10") int count
    ) {
        List<ReviewResponseDto> reviews = reviewService.getReviewsByFilmId(filmId, count);
        return ResponseEntity.ok(reviews);
    }

    @PostMapping
    public ResponseEntity<ReviewResponseDto> createReview(@Valid @RequestBody ReviewRequestDto dto) {
        Review review = reviewService.createReview(
                dto.getUserId(),
                dto.getFilmId(),
                dto.getContent(),
                dto.getIsPositive()
        );
        ReviewResponseDto responseDto = ReviewMapper.toResponseDto(review);
        return ResponseEntity.ok(responseDto);
    }

    @PutMapping
    public ResponseEntity<ReviewResponseDto> updateReview(@Valid @RequestBody ReviewRequestDto dto) {
        ReviewResponseDto responseDto = reviewService.updateReview(dto);
        return ResponseEntity.ok(responseDto);
    }

    @PutMapping("/{id}/like/{userId}")
    public ResponseEntity<LikeStatusDto> likeReview(@PathVariable Long id, @PathVariable Long userId) {
        LikeStatusDto status = reviewService.addLikeDisLike(id, userId, "LIKE");
        return ResponseEntity.ok(status);
    }

    @PutMapping("/{id}/dislike/{userId}")
    public ResponseEntity<LikeStatusDto> dislikeReview(@PathVariable Long id, @PathVariable Long userId) {
        LikeStatusDto status = reviewService.addLikeDisLike(id, userId,"DISLIKE");
        return ResponseEntity.ok(status);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteReview(@PathVariable Long id) {
        reviewService.deleteReview(id);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{id}/like/{userId}")
    public ResponseEntity<LikeStatusDto> removeLike(@PathVariable Long id, @PathVariable Long userId) {
        return ResponseEntity.ok(reviewService.removeLike(id, userId));
    }

    @DeleteMapping("/{id}/dislike/{userId}")
    public ResponseEntity<LikeStatusDto> removeDislike(@PathVariable Long id, @PathVariable Long userId) {
        return ResponseEntity.ok(reviewService.removeDislike(id, userId));
    }
}