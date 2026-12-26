package ru.yandex.practicum.filmorate.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.yandex.practicum.filmorate.dto.DirectorCreateDto;
import ru.yandex.practicum.filmorate.dto.DirectorResponseDto;
import ru.yandex.practicum.filmorate.dto.DirectorUpdateDto;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.mapper.DirectorMapper;
import ru.yandex.practicum.filmorate.model.Director;
import ru.yandex.practicum.filmorate.storage.DirectorStorage;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class DirectorService {
    private final DirectorStorage directorStorage;

    public List<DirectorResponseDto> getAllDirectors() {
        log.debug("Запрошен список всех режиссёров");
        List<Director> directors = directorStorage.getAllDirectors();
        return directors.stream().map(DirectorMapper::toDirectorResponseDto).toList();
    }

    public DirectorResponseDto getDirectorById(Long id) {
        log.debug("Запрошен режиссер с id {} ", id);
        return directorStorage.getDirectorById(id).map(DirectorMapper::toDirectorResponseDto)
                .orElseThrow(() -> new NotFoundException("Режиссер с id " + id + " не найден"));
    }

    public DirectorResponseDto createDirector(DirectorCreateDto dto) {
        Director director = DirectorMapper.toDirector(dto);
        Director createdDirector = directorStorage.createDirector(director);
        log.info("Создан режиссёр с id {}", createdDirector.getId());
        return DirectorMapper.toDirectorResponseDto(createdDirector);
    }

    public DirectorResponseDto updateDirector(DirectorUpdateDto dto) {
        Director director = DirectorMapper.toDirector(dto);
        boolean updated = directorStorage.updateDirector(director);
        if (!updated) {
            throw new NotFoundException("Режиссер с id " + director.getId() + " не найден");
        }
        log.info("Режиссёр с id {} обновлен", director.getId());
        return DirectorMapper.toDirectorResponseDto(director);
    }

    public void deleteDirector(Long id) {
        boolean deleted = directorStorage.deleteDirector(id);
        if (!deleted) {
            throw new NotFoundException("Режиссер с id " + id + " не найден");
        }
        log.info("Режиссёр с id {} удален", id);
    }
}
