package ru.yandex.practicum.filmorate.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.filmorate.dao.GenreDbStorage;
import ru.yandex.practicum.filmorate.dao.MpaDbStorage;
import ru.yandex.practicum.filmorate.dto.FilmRequestDto;
import ru.yandex.practicum.filmorate.dto.FilmResponseDto;
import ru.yandex.practicum.filmorate.dto.GenreRequestDto;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.exception.ValidationException;
import ru.yandex.practicum.filmorate.mapper.FilmMapper;
import ru.yandex.practicum.filmorate.model.Director;
import ru.yandex.practicum.filmorate.model.EventOperation;
import ru.yandex.practicum.filmorate.model.EventType;
import ru.yandex.practicum.filmorate.model.Film;
import ru.yandex.practicum.filmorate.storage.DirectorStorage;
import ru.yandex.practicum.filmorate.storage.FilmStorage;
import ru.yandex.practicum.filmorate.storage.UserStorage;

import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Slf4j
@Service
public class FilmService {
    private final FilmStorage filmStorage;
    private final UserStorage userStorage;
    private final GenreDbStorage genreDBS;
    private final MpaDbStorage mpaDBS;
    private final EventService eventService;
    private final DirectorStorage directorStorage;

    public FilmService(@Qualifier("filmDbStorage") FilmStorage filmStorage,
                       @Qualifier("userDbStorage") UserStorage userStorage,
                       GenreDbStorage genreDBS,
                       MpaDbStorage mpaDBS,
                       DirectorStorage directorStorage,
                       EventService eventService) {
        this.filmStorage = filmStorage;
        this.userStorage = userStorage;
        this.genreDBS = genreDBS;
        this.mpaDBS = mpaDBS;
        this.eventService = eventService;
        this.directorStorage = directorStorage;
    }

    public FilmResponseDto addFilm(FilmRequestDto dto) {
        Film film = FilmMapper.toFilm(dto);
        validateFilm(film);
        fillMpaAndGenres(film, dto);
        validateDirectors(film);
        Film savedFilm = filmStorage.addFilm(film);
        return FilmMapper.toFilmResponseDto(savedFilm);
    }

    public FilmResponseDto updateFilm(FilmRequestDto dto) {
        Film film = FilmMapper.toFilm(dto);
        validateFilm(film);
        fillMpaAndGenres(film, dto);
        validateDirectors(film);
        Film updatedFilm = filmStorage.updateFilm(film);
        return FilmMapper.toFilmResponseDto(updatedFilm);
    }

    public void deleteFilm(Long filmId) {
        filmStorage.deleteFilm(filmId);
        log.info("Удалён фильм с id={}", filmId);
    }

    private Film getStorageFilmById(Long filmId) {
        return filmStorage.getFilmById(filmId);
    }

    public FilmResponseDto getFilmById(Long filmId) {
        log.debug("Запрошен фильм id={}", filmId);
        Film film = getStorageFilmById(filmId);
        return FilmMapper.toFilmResponseDto(film);
    }

    public List<FilmResponseDto> getAllFilms() {
        log.debug("Запрошен список всех фильмов");
        return filmStorage.getAllFilms().stream()
                .map(FilmMapper::toFilmResponseDto)
                .toList();
    }

    @Transactional
    public FilmResponseDto addLike(Long filmId, Long userId) {
        Film film = getStorageFilmById(filmId);
        userStorage.getUserById(userId);

        boolean added = filmStorage.addLike(filmId, userId);

        eventService.addEvent(userId, filmId, EventType.LIKE, EventOperation.ADD);

        if (added) {
            log.info("Пользователь с id = {} добавил лайк фильму {}", userId, film.getName());
        } else {
            log.debug("Лайк от пользователя {} уже существует к фильму {}", userId, film.getName());
        }

        return FilmMapper.toFilmResponseDto(getStorageFilmById(filmId));
    }

    @Transactional
    public FilmResponseDto removeLike(Long filmId, Long userId) {
        Film film = getStorageFilmById(filmId);
        userStorage.getUserById(userId);
        boolean removed = filmStorage.removeLike(filmId, userId);
        if (removed) {
            eventService.addEvent(userId, filmId, EventType.LIKE, EventOperation.REMOVE);
            log.info("Лайк пользователя c id = {} к фильму {} был удален", userId, film.getName());
        } else {
            log.debug("Такого лайка от пользователя с id = {} к фильму {} не было", userId, film.getName());
        }
        return FilmMapper.toFilmResponseDto(getStorageFilmById(filmId));
    }

    public List<FilmResponseDto> getCommonFilms(Long userId, Long friendId) {
        log.debug("Запрошены общие фильмы пользователей userId={} и friendId={}", userId, friendId);
        userStorage.getUserById(userId);
        userStorage.getUserById(friendId);
        return filmStorage.getCommonFilms(userId, friendId).stream()
                .map(FilmMapper::toFilmResponseDto)
                .toList();
    }

    private void validateFilm(Film film) {
        if (film.getReleaseDate() != null && film.getReleaseDate()
                .isBefore(LocalDate.of(1895, 12, 28))) {
            log.warn("Дата релиза фильма с id = {} раньше 28 декабря 1895 года", film.getId());
            throw new ValidationException("Дата релиза фильма не может быть раньше 28 декабря 1895 года");
        }
    }

    private void fillMpaAndGenres(Film film, FilmRequestDto dto) {
        if (dto.getMpa() != null) {
            Integer mpaId = dto.getMpa().getId();
            if (mpaId == null) {
                throw new ValidationException("ID рейтинга не указан");
            }
            film.setMpa(mpaDBS.getMpaById(mpaId));
        }
        if (dto.getGenres() != null) {
            Set<Integer> genresId = new HashSet<>();

            for (GenreRequestDto genreDto : dto.getGenres()) {
                if (genreDto == null || genreDto.getId() == null) {
                    throw new ValidationException("ID жанра не указан");
                }
                if (genresId.add(genreDto.getId())) {
                    film.getGenres().add(genreDBS.getGenreById(genreDto.getId()));
                }
            }
        }
    }

    private void validateDirectors(Film film) {
        for (Director director : film.getDirectors()) {
            directorStorage.getDirectorById(director.getId())
                    .orElseThrow(() -> new NotFoundException("Режиссер с id " + director.getId() + " отсутствует"));
        }
    }

    public List<FilmResponseDto> getFilmsByDirector(Long directorId, String sortBy) {
        directorStorage.getDirectorById(directorId)
                .orElseThrow(() -> new NotFoundException("Режиссер с id " + directorId + " не найден"));

        if (!"year".equals(sortBy) && !"likes".equals(sortBy)) {
            throw new ValidationException("Неизвестный способ сортировки: " + sortBy);
        }

        List<Film> films = filmStorage.getFilmsByDirector(directorId, sortBy);
        return films.stream().map(FilmMapper::toFilmResponseDto).toList();
    }

    public List<FilmResponseDto> searchFilmsByDirectorOrTitle(String query, Set<String> by) {
        log.debug("Поиск фильмов: query={}, by={}", query, by);
        Set<String> allowedBy = Set.of("title", "director");

        if (by == null || by.isEmpty()) {
            throw new ValidationException("Критерии поиска не указаны");
        }
        if (query == null || query.isBlank()) {
            throw new ValidationException("Поисковый запрос не указан");
        }
        if (!allowedBy.containsAll(by)) {
            throw new ValidationException("Недопустимые критерии поиска");
        }
        List<FilmResponseDto> films = filmStorage.searchFilmsByDirectorOrTitle(query, by)
                .stream()
                .map(FilmMapper::toFilmResponseDto)
                .toList();
        log.debug("Найдено фильмов: {}", films.size());
        return films;
    }

    public List<FilmResponseDto> getPopularFilms(int count, Integer genreId, Integer year) {
        log.debug("Запрошены популярные фильмы: count={}, genreId={}, year={}", count, genreId, year);
        if (count <= 0) {
            throw new ValidationException("Неверно указан параметр count.");
        }
        return filmStorage.getPopularFilms(count, genreId, year)
                .stream().map(FilmMapper::toFilmResponseDto).toList();
    }

    public List<FilmResponseDto> getRecommendations(Long userId) {
        log.debug("Запрошены рекомендации для пользователя id={}", userId);

        userStorage.getUserById(userId);

        return filmStorage.getRecommendations(userId).stream().map(FilmMapper::toFilmResponseDto).toList();
    }
}
