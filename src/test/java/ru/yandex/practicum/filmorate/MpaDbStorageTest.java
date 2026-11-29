package ru.yandex.practicum.filmorate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import ru.yandex.practicum.filmorate.dao.MpaDbStorage;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.model.Mpa;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@JdbcTest
@AutoConfigureTestDatabase
@Import({MpaDbStorage.class})
public class MpaDbStorageTest {
    private final MpaDbStorage storage;

    @Autowired
    public MpaDbStorageTest(MpaDbStorage storage) {
        this.storage = storage;
    }

    @Test
    void returnsAllRatings() {
        List<Mpa> ratings = storage.getAllMpa();
        assertEquals(List.of(1, 2, 3, 4, 5), ratings.stream().map(Mpa::getId).toList());
        assertEquals(List.of("G", "PG", "PG-13", "R", "NC-17"), ratings.stream().map(Mpa::getName).toList());
    }

    @Test
    void findsRatingById() {
        Mpa mpa = storage.getMpaById(3);
        assertEquals(3, mpa.getId());
        assertEquals("PG-13", mpa.getName());
    }

    @Test
    void throwsWhenRatingDoesNotExist() {
        assertThrows(NotFoundException.class, () -> storage.getMpaById(999));
    }
}
