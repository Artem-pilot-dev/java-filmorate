package ru.yandex.practicum.filmorate.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;


@Data
public class ReviewUpdateDto {
    @NotBlank
    private String content;
    private Boolean isPositive;
}