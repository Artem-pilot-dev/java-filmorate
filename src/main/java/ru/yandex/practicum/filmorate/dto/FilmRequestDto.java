package ru.yandex.practicum.filmorate.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

@Data
public class FilmRequestDto {
    private Long id;
    @NotBlank
    private String name;
    @Size(max = 200)
    private String description;
    private LocalDate releaseDate;
    @NotNull
    @Positive
    private Integer duration;
    private MpaRequestDto mpa;
    private List<GenreRequestDto> genres;
    private List<@NotNull @Valid DirectorRequestDto> directors;
}
