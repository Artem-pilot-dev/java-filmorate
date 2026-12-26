package ru.yandex.practicum.filmorate;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import ru.yandex.practicum.filmorate.dao.*;
import ru.yandex.practicum.filmorate.dao.mapper.EventRowMapper;
import ru.yandex.practicum.filmorate.dao.mapper.ReviewRowMapper;
import ru.yandex.practicum.filmorate.dao.mapper.UserRowMapper;
import ru.yandex.practicum.filmorate.dto.*;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.model.*;
import ru.yandex.practicum.filmorate.service.EventService;
import ru.yandex.practicum.filmorate.service.FilmService;
import ru.yandex.practicum.filmorate.service.ReviewService;
import ru.yandex.practicum.filmorate.service.UserService;
import ru.yandex.practicum.filmorate.storage.EventStorage;
import ru.yandex.practicum.filmorate.storage.UserStorage;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;


@JdbcTest
@AutoConfigureTestDatabase
@Import({EventDbStorage.class, EventRowMapper.class, UserDbStorage.class, UserRowMapper.class, UserService.class,
        EventService.class, FilmService.class, FilmDbStorage.class, GenreDbStorage.class,
        MpaDbStorage.class, DirectorDbStorage.class, ReviewService.class, ReviewDbStorage.class, ReviewRowMapper.class})
class UserServiceTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EventStorage eventStorage;

    @Autowired
    private UserStorage userStorage;

    @Autowired
    private UserService userService;

    @Autowired
    private EventService eventService;

    private Long userId;
    private Long friendId;

    @BeforeEach
    void setUp() {
        jdbcTemplate.execute("DELETE FROM users");

        User testUser = new User();
        testUser.setEmail("test@test.ru");
        testUser.setLogin("test");
        testUser.setName("Test User");
        testUser.setBirthday(LocalDate.of(2000, 1, 1));
        userId = userStorage.createUser(testUser).getId();

        User secondUser = new User();
        secondUser.setEmail("second@test.ru");
        secondUser.setLogin("second");
        secondUser.setName("Second User");
        secondUser.setBirthday(LocalDate.of(1999, 9, 9));
        this.friendId = userStorage.createUser(secondUser).getId();
    }

    @Test
    void shouldAddAndRemoveFriend() {
        //add friend
        UserResponseDto addedFriend = userService.addFriend(userId, friendId);
        assertThat(addedFriend.getFriends()).contains(friendId);

        //feed
        List<Event> events = eventStorage.getFeedByUserId(userId);
        assertThat(events.getFirst().getEventType()).isEqualTo(EventType.FRIEND);
        assertThat(events.getFirst().getOperation()).isEqualTo(EventOperation.ADD);

        //remove friend
        UserResponseDto removedFriend = userService.removeFriend(userId, friendId);
        assertThat(removedFriend.getFriends()).isEmpty();

        //feed
        events = eventStorage.getFeedByUserId(userId);
        assertThat(events.get(1).getEventType()).isEqualTo(EventType.FRIEND);
        assertThat(events.get(1).getOperation()).isEqualTo(EventOperation.REMOVE);
    }

    @Test
    void notAddDuplicateFriend() {
        //add friend
        userService.addFriend(userId, friendId);

        //duplicate add friend
        UserResponseDto result = userService.addFriend(userId, friendId);
        assertThat(result.getFriends()).hasSize(1);
        assertThat(result.getFriends()).contains(friendId);
    }

    @Test
    void removeNonExistingFriend() {
        //remove
        UserResponseDto result = userService.removeFriend(userId, friendId);

        //check
        assertThat(result.getFriends()).isEmpty();

        //feed
        List<Event> events = eventStorage.getFeedByUserId(userId);
        assertThat(events).isEmpty();
    }

    @Test
    void shouldReturnEmptyListForUserWithoutEvents() {
        List<EventResponseDto> events = eventService.getFeedByUserId(userId);
        assertThat(events).isEmpty();
    }

    @Test
    void shouldThrowNotFoundExceptionForNonExistingUser() {
        assertThatThrownBy(() -> eventService.getFeedByUserId(777L))
                .isInstanceOf(NotFoundException.class);
    }
}