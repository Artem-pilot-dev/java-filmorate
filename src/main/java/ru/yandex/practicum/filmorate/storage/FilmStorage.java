package ru.yandex.practicum.filmorate.storage;

import ru.yandex.practicum.filmorate.model.Film;

import java.util.List;
import java.util.Set;

public interface FilmStorage {

    Film addFilm(Film film);

    Film getFilmById(Long filmId);

    List<Film> getAllFilms();

    Film updateFilm(Film film);

    void deleteFilm(Long filmId);

    boolean addLike(Long filmId, Long userId);

    boolean removeLike(Long filmId, Long userId);

    List<Film> getFilmsByDirector(Long directorId, String sortBy);

    List<Film> getCommonFilms(Long userId, Long friendId);

    List<Film> searchFilmsByDirectorOrTitle(String query, Set<String> by);

    List<Film> getPopularFilms(int count, Integer genreId, Integer year);

    List<Film> getRecommendations(Long userId);
}
