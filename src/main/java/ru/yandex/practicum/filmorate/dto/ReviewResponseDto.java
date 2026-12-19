package ru.yandex.practicum.filmorate.dto;

import lombok.Data;
import java.time.LocalDateTime;

@Data
public class ReviewResponseDto {
    private Long id;
    private Long userId;
    private Long filmId;
    private String content;
    private Boolean isPositive;
    private Integer useful;
    private LocalDateTime reviewTime;
}