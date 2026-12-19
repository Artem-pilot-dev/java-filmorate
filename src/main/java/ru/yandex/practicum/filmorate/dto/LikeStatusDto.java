package ru.yandex.practicum.filmorate.dto;

import lombok.AllArgsConstructor;
import lombok.Data;


@Data
@AllArgsConstructor
public class LikeStatusDto {
    private final Long reviewId;
    private final Long userId;
    private final Integer usefulCount;
}