package ru.yandex.practicum.filmorate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import ru.yandex.practicum.filmorate.dao.EventDbStorage;
import ru.yandex.practicum.filmorate.dao.UserDbStorage;
import ru.yandex.practicum.filmorate.dao.mapper.EventRowMapper;
import static org.assertj.core.api.Assertions.assertThat;
import ru.yandex.practicum.filmorate.model.Event;
import ru.yandex.practicum.filmorate.model.EventOperation;
import ru.yandex.practicum.filmorate.model.EventType;
import ru.yandex.practicum.filmorate.model.User;
import ru.yandex.practicum.filmorate.storage.EventStorage;
import ru.yandex.practicum.filmorate.storage.UserStorage;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;


@JdbcTest
@AutoConfigureTestDatabase
@Import({EventDbStorage.class, EventRowMapper.class,  UserDbStorage.class})
class EventDbStorageTest {

    @Autowired
    private EventStorage eventStorage;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private UserStorage userStorage;

    private final Long userId = 1L;
    private final Long entityId = 1L;

    @BeforeEach
    void startStep() {
        jdbcTemplate.execute("DELETE FROM events");
        jdbcTemplate.execute("DELETE FROM users");
    }

    @Test
    void mustReturnEventsByUserId() {
        User testUser = new User();
        testUser.setEmail("test@test.ru");
        testUser.setLogin("test");
        testUser.setName("Test User");
        testUser.setBirthday(LocalDate.of(2000,1,1));

        User createdUser = userStorage.createUser(testUser);
        Long userId = createdUser.getId();

        createTestEvent(EventType.FRIEND, EventOperation.ADD);
        createTestEvent(EventType.REVIEW, EventOperation.ADD);

        List<Event> events = eventStorage.getFeedByUserId(userId);

        assertThat(events).hasSize(2);
        assertThat(events).extracting("eventType")
                .containsExactly(EventType.FRIEND, EventType.REVIEW);
    }

    @Test
    void mustReturnEmptyListForNonExistingUser() {
        List<Event> events = eventStorage.getFeedByUserId(777L);
        assertThat(events).isEmpty();
    }

    private Event createTestEvent(EventType type, EventOperation operation) {
        Event event = new Event();
        event.setIdUser(userId);
        event.setIdEntity(entityId);
        event.setEventType(type);
        event.setOperation(operation);
        event.setEventTime(LocalDateTime.now());

        eventStorage.addFeed(event);
        return event;
    }
}