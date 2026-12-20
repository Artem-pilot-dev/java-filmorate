package ru.yandex.practicum.filmorate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import ru.yandex.practicum.filmorate.dao.FilmDbStorage;
import ru.yandex.practicum.filmorate.dao.UserDbStorage;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.model.Film;
import ru.yandex.practicum.filmorate.model.Genre;
import ru.yandex.practicum.filmorate.model.Mpa;
import ru.yandex.practicum.filmorate.model.User;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

@JdbcTest
@AutoConfigureTestDatabase
@Import({FilmDbStorage.class, UserDbStorage.class})
public class FilmDbStorageTest {
    private final FilmDbStorage filmStorage;
    private final UserDbStorage userStorage;

    @Autowired
    public FilmDbStorageTest(FilmDbStorage filmStorage, UserDbStorage userStorage) {
        this.filmStorage = filmStorage;
        this.userStorage = userStorage;
    }

    private Film saveFilm(String name) {
        Film film = new Film();
        film.setName(name);
        film.setDescription("Description");
        film.setDuration(90);
        film.setReleaseDate(LocalDate.of(2000, 1, 1));
        Mpa mpa = new Mpa();
        mpa.setId(3);
        film.setMpa(mpa);
        film.setGenres(List.of(genre(3), genre(1)));
        return filmStorage.addFilm(film);
    }

    private Genre genre(Integer id) {
        Genre genre = new Genre();
        genre.setId(id);
        return genre;
    }

    private User saveUser() {
        User user = new User();
        user.setName("User");
        user.setLogin("reader");
        user.setEmail("reader@example.com");
        user.setBirthday(LocalDate.of(1995, 1, 1));
        return userStorage.createUser(user);
    }

    @Test
    void createsFilmAndLoadsRatingAndGenres() {
        Film saved = saveFilm("Film");
        assertNotNull(saved.getId());
        assertTrue(saved.getId() > 0);
        Film found = filmStorage.getFilmById(saved.getId());
        assertEquals(saved, found);
        assertEquals(saved.getId(), found.getId());
        assertEquals("Film", found.getName());
        assertEquals("PG-13", found.getMpa().getName());
        assertEquals(List.of(1, 3), found.getGenres().stream().map(Genre::getId).toList());
    }

    @Test
    void returnsAllFilms() {
        Film first = saveFilm("First");
        Film second = saveFilm("Second");
        assertEquals(List.of(first, second), filmStorage.getAllFilms());
    }

    @Test
    void updatesFilmAndPreservesLikes() {
        Film first = saveFilm("First");
        Film second = saveFilm("Second");
        User user = saveUser();
        filmStorage.addLike(first.getId(), user.getId());
        first.setName("Updated");
        first.setDuration(120);
        first.getMpa().setId(4);
        first.setGenres(List.of(genre(2)));
        filmStorage.updateFilm(first);
        Film found = filmStorage.getFilmById(first.getId());
        assertEquals("Updated", found.getName());
        assertEquals(120, found.getDuration());
        assertEquals("R", found.getMpa().getName());
        assertEquals(List.of(2), found.getGenres().stream().map(Genre::getId).toList());
        assertEquals(Set.of(user.getId()), found.getLikes());
        assertEquals(second, filmStorage.getFilmById(second.getId()));
    }

    @Test
    void deletesOnlyRequestedFilm() {
        Film first = saveFilm("First");
        Film second = saveFilm("Second");
        filmStorage.deleteFilm(first.getId());
        assertThrows(NotFoundException.class, () -> filmStorage.getFilmById(first.getId()));
        assertEquals(List.of(second), filmStorage.getAllFilms());
    }

    @Test
    void rejectsUnknownFilm() {
        assertThrows(NotFoundException.class, () -> filmStorage.getFilmById(999L));
    }

    @Test
    void addsLikeWithoutDuplicates() {
        Film first = saveFilm("First");
        User user = saveUser();
        assertTrue(filmStorage.addLike(first.getId(), user.getId()));
        assertFalse(filmStorage.addLike(first.getId(), user.getId()));
        assertEquals(Set.of(user.getId()), filmStorage.getFilmById(first.getId()).getLikes());
        assertEquals(Set.of(user.getId()), filmStorage.getAllFilms().getFirst().getLikes());
    }

    @Test
    void removesLike() {
        Film film = saveFilm("Film");
        User user = saveUser();
        filmStorage.addLike(film.getId(), user.getId());
        assertTrue(filmStorage.removeLike(film.getId(), user.getId()));
        assertFalse(filmStorage.removeLike(film.getId(), user.getId()));
        assertTrue(filmStorage.getFilmById(film.getId()).getLikes().isEmpty());
    }

    @Test
    void returnsCommonFilmsSortedByPopularity() {
        Film lessPopular = saveFilm("Less popular");
        Film morePopular = saveFilm("More popular");
        Film onlyUserLiked = saveFilm("Only user liked");
        User user = saveUser();
        User friend = saveUser();
        User thirdUser = saveUser();

        filmStorage.addLike(lessPopular.getId(), user.getId());
        filmStorage.addLike(lessPopular.getId(), friend.getId());

        filmStorage.addLike(morePopular.getId(), user.getId());
        filmStorage.addLike(morePopular.getId(), friend.getId());
        filmStorage.addLike(morePopular.getId(), thirdUser.getId());

        filmStorage.addLike(onlyUserLiked.getId(), user.getId());

        List<Film> common = filmStorage.getCommonFilms(user.getId(), friend.getId());
        assertEquals(List.of(morePopular.getId(), lessPopular.getId()),
                common.stream().map(Film::getId).toList());
        assertEquals(Set.of(user.getId(), friend.getId(), thirdUser.getId()),
                common.getFirst().getLikes());
        assertEquals(List.of(1, 3), common.getFirst().getGenres().stream().map(Genre::getId).toList());
    }

    @Test
    void returnsEmptyListWhenNoCommonFilms() {
        Film first = saveFilm("First");
        Film second = saveFilm("Second");
        User user = saveUser();
        User friend = saveUser();

        filmStorage.addLike(first.getId(), user.getId());
        filmStorage.addLike(second.getId(), friend.getId());

        assertTrue(filmStorage.getCommonFilms(user.getId(), friend.getId()).isEmpty());
    }
}