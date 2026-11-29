package ru.yandex.practicum.filmorate.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class MpaResponseDto {
    private final Integer id;
    private final String name;
}