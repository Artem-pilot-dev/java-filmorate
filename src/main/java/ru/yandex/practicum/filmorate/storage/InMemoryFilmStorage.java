package ru.yandex.practicum.filmorate.storage;

import org.springframework.stereotype.Component;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.exception.ValidationException;
import ru.yandex.practicum.filmorate.model.Film;

import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Component
public class InMemoryFilmStorage implements FilmStorage {
    private final Map<Long, Film> films = new HashMap<>();

    @Override
    public Film addFilm(Film film) {
        film.setId(getNextId());
        films.put(film.getId(), film);
        return film;
    }

    @Override
    public Film getFilmById(Long filmId) {
        Film film = films.get(filmId);
        if (film == null) {
            throw new NotFoundException("Фильма с таким id отсутствует");
        }
        return film;
    }

    @Override
    public List<Film> getAllFilms() {
        return films.values().stream().toList();
    }

    @Override
    public Film updateFilm(Film film) {
        if (film.getId() == null) {
            throw new ValidationException("id фильма не указан");
        }
        Film savedFilm = getFilmById(film.getId());
        film.setLikes(savedFilm.getLikes());
        films.put(film.getId(), film);
        return film;
    }

    @Override
    public void deleteFilm(Long filmId) {
        getFilmById(filmId);
        films.remove(filmId);
    }

    @Override
    public boolean addLike(Long filmId, Long userId) {
        return getFilmById(filmId).getLikes().add(userId);
    }

    @Override
    public boolean removeLike(Long filmId, Long userId) {
        return getFilmById(filmId).getLikes().remove(userId);
    }

    @Override
    public List<Film> getCommonFilms(Long userId, Long friendId) {
        return films.values().stream()
                .filter(film -> film.getLikes().contains(userId) && film.getLikes().contains(friendId))
                .sorted(Comparator.comparingInt((Film film) -> film.getLikes().size()).reversed()
                        .thenComparingLong(Film::getId)).toList();
    }

    private long getNextId() {
        long currentMaxId = films.keySet()
                .stream()
                .mapToLong(id -> id)
                .max()
                .orElse(0);
        return ++currentMaxId;
    }

    @Override
    public List<Film> getFilmsByDirector(Long directorId, String sortBy) {
        Comparator<Film> comparator = switch (sortBy) {
            case "year" -> Comparator.comparing(Film::getReleaseDate,
                    Comparator.nullsLast(Comparator.naturalOrder()));
            case "likes" -> Comparator.comparingInt((Film film) -> film.getLikes().size()).reversed();
            default -> throw new ValidationException("Неизвестный способ сортировки: " + sortBy);
        };

        return films.values().stream()
                .filter(film -> film.getDirectors()
                        .stream().anyMatch(director -> Objects.equals(director.getId(), directorId)))
                .sorted(comparator).toList();
    }

    @Override
    public List<Film> searchFilmsByDirectorOrTitle(String query, Set<String> by) {
        String pattern = query.toLowerCase();
        Comparator<Film> comparator = Comparator.comparingInt((Film film) -> film.getLikes().size())
                .reversed().thenComparingLong(Film::getId);
        return films.values().stream().filter(film -> (by.contains("title")
                && film.getName().toLowerCase().contains(pattern)) || (by.contains("director")
                && film.getDirectors().stream()
                .anyMatch(director -> director.getName().toLowerCase()
                        .contains(pattern)))).sorted(comparator).toList();
    }

    @Override
    public List<Film> getPopularFilms(int count, Integer genreId, Integer year) {
        return films.values().stream()
                .filter(film -> genreId == null || film.getGenres().stream()
                        .anyMatch(genre -> Objects.equals(genre.getId(), genreId)))
                .filter(film -> year == null || (film.getReleaseDate() != null &&
                        Objects.equals(film.getReleaseDate().getYear(), year)))
                .sorted(Comparator.comparingInt((Film film) -> film.getLikes().size())
                        .reversed()
                        .thenComparingLong(Film::getId)).limit(count)
                .toList();
    }

    @Override
    public List<Film> getRecommendations(Long userId) {
        Map<Long, Integer> commonLikes = new HashMap<>();

        for (Film film : films.values()) {
            if (film.getLikes().contains(userId)) {
                for (Long otherUserId : film.getLikes()) {
                    if (!Objects.equals(userId, otherUserId)) {
                        commonLikes.merge(otherUserId, 1, Integer::sum);
                    }
                }
            }
        }

        Long bestUserId = null;
        int maxCommonLikes = 0;

        for (Map.Entry<Long, Integer> entry : commonLikes.entrySet()) {
            if (entry.getValue() > maxCommonLikes
                    || (entry.getValue() == maxCommonLikes
                    && entry.getKey() < bestUserId)) {
                bestUserId = entry.getKey();
                maxCommonLikes = entry.getValue();
            }
        }

        if (bestUserId == null) {
            return List.of();
        }

        Long similarUserId = bestUserId;

        return films.values().stream()
                .filter(film -> film.getLikes().contains(similarUserId))
                .filter(film -> !film.getLikes().contains(userId))
                .sorted(Comparator.comparingLong(Film::getId))
                .toList();
    }
}
