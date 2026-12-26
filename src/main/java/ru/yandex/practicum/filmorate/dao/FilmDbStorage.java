package ru.yandex.practicum.filmorate.dao;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.filmorate.dao.mapper.FilmRowMapper;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.exception.ValidationException;
import ru.yandex.practicum.filmorate.model.Director;
import ru.yandex.practicum.filmorate.model.Film;
import ru.yandex.practicum.filmorate.model.Genre;
import ru.yandex.practicum.filmorate.storage.FilmStorage;

import java.sql.PreparedStatement;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Repository("filmDbStorage")
public class FilmDbStorage implements FilmStorage {
    private static final FilmRowMapper FILM_ROW_MAPPER = new FilmRowMapper();
    private final JdbcTemplate jdbc;

    public FilmDbStorage(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Transactional
    @Override
    public Film addFilm(Film film) {
        String sql = """
                INSERT INTO films (name, description, release_date, duration,rating_id)
                VALUES(?,?,?,?,?)""";
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(sql, new String[]{"ID"});
            statement.setString(1, film.getName());
            statement.setString(2, film.getDescription());
            statement.setObject(3, film.getReleaseDate());
            statement.setInt(4, film.getDuration());
            statement.setObject(5, film.getMpa() == null ? null : film.getMpa().getId());
            return statement;
        }, keyHolder);
        Number id = keyHolder.getKey();
        if (id == null) {
            throw new IllegalStateException("База данных не вернула ID фильма");
        }
        film.setId(id.longValue());
        saveFilmGenres(film);
        saveFilmDirectors(film);
        return getFilmById(film.getId());
    }

    @Override
    public Film getFilmById(Long id) {
        String sql = """
                SELECT f.id, f.name, f.description,f.release_date, f.duration,
                f.rating_id, r.code AS rating_code
                FROM films AS f
                LEFT JOIN ratings r ON f.rating_id=r.id
                WHERE f.id = ?""";
        Film film = jdbc.query(sql, FILM_ROW_MAPPER, id)
                .stream().findFirst()
                .orElseThrow(() -> new NotFoundException("Фильм с ID " + id + " не найден"));
        loadGenres(List.of(film));
        loadLikes(List.of(film));
        loadDirectors(List.of(film));
        return film;
    }

    @Override
    public List<Film> getAllFilms() {
        String sql = """
                SELECT f.id, f.name, f.description, f.release_date, f.duration,
                f.rating_id,r.code AS rating_code
                FROM films AS f
                LEFT JOIN ratings r ON f.rating_id=r.id
                ORDER BY f.id""";
        List<Film> films = jdbc.query(sql, FILM_ROW_MAPPER);
        loadGenres(films);
        loadLikes(films);
        loadDirectors(films);
        return films;
    }

    @Transactional
    @Override
    public Film updateFilm(Film film) {
        if (film.getId() == null) {
            throw new ValidationException("ID фильма не указан");
        }
        String sql = """
                UPDATE films
                SET name = ?,description = ?, release_date = ?,duration = ?, rating_id = ?
                WHERE id = ?""";

        int updateRow = jdbc.update(sql,
                film.getName(),
                film.getDescription(),
                film.getReleaseDate(),
                film.getDuration(),
                film.getMpa() == null ? null : film.getMpa().getId(),
                film.getId());

        if (updateRow == 0) {
            throw new NotFoundException("Фильм с ID " + film.getId() + " не найден");
        }
        jdbc.update("DELETE FROM film_genres WHERE id_film = ?", film.getId());
        saveFilmGenres(film);
        jdbc.update("DELETE FROM film_directors WHERE id_film = ?", film.getId());
        saveFilmDirectors(film);

        return getFilmById(film.getId());
    }

    @Override
    public void deleteFilm(Long id) {
        String sql = """
                DELETE FROM films
                WHERE id = ?""";
        int deleteRow = jdbc.update(sql, id);
        if (deleteRow == 0) {
            throw new NotFoundException("Фильм с ID " + id + " не найден");
        }
    }

    @Override
    public boolean addLike(Long filmId, Long userId) {
        String sql = """
                INSERT INTO film_likes
                VALUES(?, ?)""";
        try {
            return jdbc.update(sql, filmId, userId) > 0;
        } catch (DuplicateKeyException e) {
            return false;
        }
    }

    @Override
    public boolean removeLike(Long filmId, Long userId) {
        String sql = """
                DELETE FROM film_likes
                WHERE id_film = ? AND id_user = ?""";
        return jdbc.update(sql, filmId, userId) > 0;
    }

    @Override
    public List<Film> getCommonFilms(Long userId, Long friendId) {
        String sql = """
                SELECT f.id, f.name, f.description, f.release_date, f.duration,
                       f.rating_id, r.code AS rating_code
                FROM films AS f
                LEFT JOIN ratings r ON f.rating_id = r.id
                JOIN film_likes fl1 ON f.id = fl1.id_film AND fl1.id_user = ?
                JOIN film_likes fl2 ON f.id = fl2.id_film AND fl2.id_user = ?
                LEFT JOIN film_likes fl_all ON f.id = fl_all.id_film
                GROUP BY f.id, f.name, f.description, f.release_date, f.duration, f.rating_id, r.code
                ORDER BY COUNT(fl_all.id_user) DESC, f.id""";
        List<Film> films = jdbc.query(sql, FILM_ROW_MAPPER, userId, friendId);
        loadGenres(films);
        loadLikes(films);
        loadDirectors(films);
        return films;
    }

    private void saveFilmGenres(Film film) {
        if (film.getGenres() == null) {
            return;
        }
        String sql = """
                INSERT INTO film_genres(id_film, id_genre)
                VALUES(?, ?)""";
        for (Genre genre : film.getGenres()) {
            jdbc.update(sql, film.getId(), genre.getId());
        }
    }

    private void loadGenres(List<Film> films) {
        if (films.isEmpty()) {
            return;
        }
        Map<Long, Film> filmsById = new HashMap<>();
        for (Film film : films) {
            filmsById.put(film.getId(), film);
        }
        String placeholders = String.join(",", Collections.nCopies(filmsById.size(), "?"));
        String sql = """
                SELECT fg.id_film, g.id, g.name
                FROM film_genres AS fg
                JOIN genre g ON fg.id_genre=g.id
                WHERE fg.id_film IN (%s)
                ORDER BY fg.id_film,g.id""".formatted(placeholders);
        jdbc.query(sql, rs -> {
            Genre genre = new Genre();
            genre.setId(rs.getInt("id"));
            genre.setName(rs.getString("name"));
            Film film = filmsById.get(rs.getLong("id_film"));
            film.getGenres().add(genre);
        }, filmsById.keySet().toArray());
    }

    private void loadLikes(List<Film> films) {
        if (films.isEmpty()) {
            return;
        }
        Map<Long, Film> filmsById = new HashMap<>();
        for (Film film : films) {
            filmsById.put(film.getId(), film);
        }
        String placeholders = String.join(",", Collections.nCopies(filmsById.size(), "?"));
        String sql = """
                SELECT id_film, id_user
                FROM film_likes
                WHERE id_film IN (%s)"""
                .formatted(placeholders);
        jdbc.query(sql, rs -> {
            Film film = filmsById.get(rs.getLong("id_film"));
            film.getLikes().add(rs.getLong("id_user"));
        }, filmsById.keySet().toArray());
    }

    private void saveFilmDirectors(Film film) {
        if (film.getDirectors() == null) {
            return;
        }
        String sql = """
                INSERT INTO film_directors(id_film, id_director)
                VALUES (?,?)""";
        for (Director director : film.getDirectors()) {
            jdbc.update(sql, film.getId(), director.getId());
        }
    }

    private void loadDirectors(List<Film> films) {
        if (films.isEmpty()) {
            return;
        }
        Map<Long, Film> filmsById = new HashMap<>();
        for (Film film : films) {
            filmsById.put(film.getId(), film);
        }
        String placeholder = String.join(",", Collections.nCopies(filmsById.size(), "?"));
        String sql = """
                SELECT fd.id_film, d.id, d.name
                FROM film_directors AS fd
                JOIN directors d ON fd.id_director = d.id
                WHERE fd.id_film IN (%s)
                ORDER BY fd.id_film, d.id
                """.formatted(placeholder);
        jdbc.query(sql, rs -> {
            Film film = filmsById.get(rs.getLong("id_film"));
            Director director = new Director();
            director.setId(rs.getLong("id"));
            director.setName(rs.getString("name"));
            film.getDirectors().add(director);
        }, filmsById.keySet().toArray());
    }

    @Override
    public List<Film> getFilmsByDirector(Long directorId, String sortBy) {
        String sqlByYear = """
                SELECT f.id, f.name, f.description, f.release_date, f.duration,
                f.rating_id,r.code AS rating_code
                FROM films AS f
                LEFT JOIN ratings r ON f.rating_id=r.id
                JOIN film_directors fd ON fd.id_film = f.id
                WHERE fd.id_director = ?
                ORDER BY f.release_date ASC""";

        String sqlByLikes = """
                SELECT f.id, f.name, f.description, f.release_date, f.duration,
                f.rating_id,r.code AS rating_code
                FROM films AS f
                LEFT JOIN ratings r ON f.rating_id=r.id
                JOIN film_directors fd ON fd.id_film = f.id
                LEFT JOIN film_likes fl ON fl.id_film = f.id
                WHERE fd.id_director = ?
                GROUP BY f.id, f.name, f.description, f.release_date, f.duration,
                f.rating_id,r.code
                ORDER BY COUNT(fl.id_user) DESC
                """;
        List<Film> films = switch (sortBy) {
            case "year" -> jdbc.query(sqlByYear, FILM_ROW_MAPPER, directorId);

            case "likes" -> jdbc.query(sqlByLikes, FILM_ROW_MAPPER, directorId);
            default -> throw new ValidationException("Неизвестный способ сортировки: " + sortBy);
        };
        loadGenres(films);
        loadLikes(films);
        loadDirectors(films);
        return films;
    }

    @Override
    public List<Film> searchFilmsByDirectorOrTitle(String query, Set<String> by) {
        String pattern = "%" + query + "%";
        String condition;
        Object[] params;

        if (by.contains("title") && by.contains("director")) {
            condition = "LOWER(f.name) LIKE LOWER(?) OR LOWER(d.name) LIKE LOWER(?)";
            params = new Object[]{pattern, pattern};
        } else if (by.contains("title")) {
            condition = "LOWER(f.name) LIKE LOWER(?)";
            params = new Object[]{pattern};
        } else if (by.contains("director")) {
            condition = "LOWER(d.name) LIKE LOWER(?)";
            params = new Object[]{pattern};
        } else {
            throw new ValidationException("Введены не верные параметры запроса");
        }

        String sql = """
                SELECT f.id, f.name, f.description, f.release_date, f.duration,
                f.rating_id,r.code AS rating_code
                FROM films AS f
                LEFT JOIN ratings r ON f.rating_id=r.id
                LEFT JOIN film_directors fd ON f.id = fd.id_film
                LEFT JOIN directors d ON fd.id_director = d.id
                LEFT JOIN film_likes fl ON f.id = fl.id_film
                WHERE %s
                GROUP BY f.id, f.name, f.description, f.release_date, f.duration,
                f.rating_id,r.code
                ORDER BY COUNT(DISTINCT fl.id_user) DESC, f.id ASC
                """.formatted(condition);
        List<Film> films = jdbc.query(sql, FILM_ROW_MAPPER, params);
        loadGenres(films);
        loadLikes(films);
        loadDirectors(films);
        return films;
    }

    @Override
    public List<Film> getPopularFilms(int count, Integer genreId, Integer year) {
        String sql = """
                SELECT f.id, f.name, f.description, f.release_date, f.duration,
                       f.rating_id, r.code AS rating_code
                FROM films AS f
                LEFT JOIN ratings r ON f.rating_id = r.id
                LEFT JOIN film_genres fg ON fg.id_film = f.id
                LEFT JOIN film_likes fl ON fl.id_film = f.id
                WHERE (? IS NULL OR fg.id_genre = ?)
                AND (? IS NULL OR YEAR(f.release_date) = ?)
                GROUP BY f.id, f.name, f.description, f.release_date, f.duration, f.rating_id, r.code
                ORDER BY COUNT (DISTINCT fl.id_user) DESC, f.id ASC
                LIMIT ?
                """;
        List<Film> films = jdbc.query(sql, FILM_ROW_MAPPER, genreId, genreId, year, year, count);
        loadGenres(films);
        loadLikes(films);
        loadDirectors(films);
        return films;
    }

    @Override
    public List<Film> getRecommendations(Long userId) {
        String sql = """
            SELECT f.id, f.name, f.description,
                   f.release_date, f.duration,
                   f.rating_id, r.code AS rating_code
            FROM films AS f
            LEFT JOIN ratings r ON f.rating_id = r.id
            JOIN film_likes fl ON f.id = fl.id_film
            WHERE fl.id_user = (
                SELECT other.id_user
                FROM film_likes mine
                JOIN film_likes other
                    ON mine.id_film = other.id_film
                WHERE mine.id_user = ?
                    AND other.id_user <> mine.id_user
                GROUP BY other.id_user
                ORDER BY COUNT(*) DESC, other.id_user ASC
                LIMIT 1)
            AND NOT EXISTS (
                SELECT 1
                FROM film_likes own
                WHERE own.id_film = f.id
                    AND own.id_user = ?)
            ORDER BY f.id
            """;

        List<Film> films = jdbc.query(sql, FILM_ROW_MAPPER, userId, userId);
        loadGenres(films);
        loadLikes(films);
        loadDirectors(films);
        return films;
    }
}
