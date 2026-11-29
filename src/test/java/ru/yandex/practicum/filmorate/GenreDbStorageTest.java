package ru.yandex.practicum.filmorate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import ru.yandex.practicum.filmorate.dao.GenreDbStorage;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.model.Genre;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.ANY)
@Import(GenreDbStorage.class)
class GenreDbStorageTest {

    private final GenreDbStorage storage;

    @Autowired
    GenreDbStorageTest(GenreDbStorage storage) {
        this.storage = storage;
    }

    @Test
    void returnsAllGenres() {
        List<Genre> genres = storage.getAllGenres();
        assertEquals(List.of(1, 2, 3, 4, 5, 6), genres.stream().map(Genre::getId).toList());
        assertEquals(List.of("Комедия", "Драма", "Мультфильм", "Триллер", "Документальный", "Боевик"),
                genres.stream().map(Genre::getName).toList());
    }

    @Test
    void findsGenreById() {
        Genre genre = storage.getGenreById(1);
        assertEquals(1, genre.getId());
        assertEquals("Комедия", genre.getName());
    }

    @Test
    void throwsWhenGenreDoesNotExist() {
        assertThrows(NotFoundException.class, () -> storage.getGenreById(999));
    }
}
