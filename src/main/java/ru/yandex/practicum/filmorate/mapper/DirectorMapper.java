package ru.yandex.practicum.filmorate.mapper;

import ru.yandex.practicum.filmorate.dto.DirectorCreateDto;
import ru.yandex.practicum.filmorate.dto.DirectorRequestDto;
import ru.yandex.practicum.filmorate.dto.DirectorResponseDto;
import ru.yandex.practicum.filmorate.dto.DirectorUpdateDto;
import ru.yandex.practicum.filmorate.model.Director;

public final class DirectorMapper {
    private DirectorMapper() {

    }

    public static Director toDirector(DirectorCreateDto dto) {
        Director director = new Director();
        director.setName(dto.getName());
        return director;
    }

    public static Director toDirector(DirectorUpdateDto dto) {
        Director director = new Director();
        director.setId(dto.getId());
        director.setName(dto.getName());
        return director;
    }

    public static DirectorResponseDto toDirectorResponseDto(Director director) {
        DirectorResponseDto directorRespDto = new DirectorResponseDto();
        directorRespDto.setId(director.getId());
        directorRespDto.setName(director.getName());
        return directorRespDto;
    }

    public static Director toDirector(DirectorRequestDto dto) {
        Director director = new Director();
        director.setId(dto.getId());
        return director;
    }

}
