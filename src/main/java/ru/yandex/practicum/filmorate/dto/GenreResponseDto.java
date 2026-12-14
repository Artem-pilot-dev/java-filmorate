package ru.yandex.practicum.filmorate.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class GenreResponseDto {
    private final Integer id;
    private final String name;
}
