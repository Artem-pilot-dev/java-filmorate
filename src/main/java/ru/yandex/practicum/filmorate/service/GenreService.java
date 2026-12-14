package ru.yandex.practicum.filmorate.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.yandex.practicum.filmorate.dao.GenreDbStorage;
import ru.yandex.practicum.filmorate.dto.GenreResponseDto;
import ru.yandex.practicum.filmorate.model.Genre;

import java.util.List;

@Slf4j
@Service
public class GenreService {
    private final GenreDbStorage genreDBS;

    public GenreService(GenreDbStorage genreDBS) {
        this.genreDBS = genreDBS;
    }

    public List<GenreResponseDto> getAllGenres() {
        log.debug("Запрошен список жанров");
        return genreDBS.getAllGenres().stream()
                .map(this::toResponseDto).toList();
    }

    public GenreResponseDto getGenreById(Integer id) {
        log.debug("Запрошен жанр id={}", id);
        return toResponseDto(genreDBS.getGenreById(id));
    }

    private GenreResponseDto toResponseDto(Genre genre) {
        return new GenreResponseDto(genre.getId(), genre.getName());
    }
}
