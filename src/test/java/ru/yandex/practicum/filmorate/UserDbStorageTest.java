package ru.yandex.practicum.filmorate;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import ru.yandex.practicum.filmorate.dao.UserDbStorage;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.model.User;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

@JdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.ANY)
@Import(UserDbStorage.class)
public class UserDbStorageTest {
    private final UserDbStorage userDBS;
    private final JdbcTemplate jdbc;

    @Autowired
    UserDbStorageTest(UserDbStorage userDBS, JdbcTemplate jdbc) {
        this.userDBS = userDBS;
        this.jdbc = jdbc;
    }

    @Test
    void createsUserAndReadsItById() {
        User user = new User();
        user.setEmail("reader@example.com");
        user.setLogin("reader");
        user.setName("Reader");
        user.setBirthday(LocalDate.of(1995, 4, 12));

        User created = userDBS.createUser(user);
        assertNotNull(created.getId());
        assertTrue(created.getId() > 0);

        User found = userDBS.getUserById(created.getId());
        assertEquals(created, found);
    }

    @Test
    void throwsWhenUserDoesNotExist() {
        assertThrows(NotFoundException.class,
                () -> userDBS.getUserById(999L));
    }

    @Test
    void resultAllUsersInOrder() {
        User first = saveUser("first");
        User second = saveUser("second");
        assertEquals(List.of(first, second), userDBS.getAllUsers());
    }

    @Test
    void updateUser() {
        User user = saveUser("reader");
        user.setEmail("updated@example.ru");
        user.setBirthday(LocalDate.of(1996, 5, 20));
        userDBS.updateUser(user);

        User found = userDBS.getUserById(user.getId());
        assertEquals("updated@example.ru", found.getEmail());
        assertEquals(LocalDate.of(1996, 5, 20), found.getBirthday());
    }

    @Test
    void deleteOnlyRequestedUser() {
        User removed = saveUser("Shacal");
        User saved = saveUser("Tony");
        userDBS.deleteUser(removed.getId());
        assertEquals(List.of(saved), userDBS.getAllUsers());
    }

    private User saveUser(String login) {
        User user = new User();
        user.setLogin(login);
        user.setEmail(login + "@example.ru");
        return userDBS.createUser(user);
    }

    @Test
    void addsFriendOnlyToSender() {
        User sender = saveUser("sender");
        User receiver = saveUser("receiver");
        userDBS.addFriend(sender.getId(), receiver.getId());
        assertEquals(Set.of(receiver.getId()), userDBS.getUserById(sender.getId()).getFriends());
        assertTrue(userDBS.getUserById(receiver.getId()).getFriends().isEmpty());
    }

    @Test
    void removesOnlyOneDirection() {
        User first = saveUser("first");
        User second = saveUser("second");
        userDBS.addFriend(first.getId(), second.getId());
        userDBS.addFriend(second.getId(), first.getId());
        userDBS.removeFriend(first.getId(), second.getId());
        assertTrue(userDBS.getUserById(first.getId()).getFriends().isEmpty());
        assertEquals(Set.of(first.getId()), userDBS.getUserById(second.getId()).getFriends());
    }

    @Test
    void updateUsefulAfterRemoveUsers() {
        Long user1 = saveUser("user1").getId();
        Long user2 = saveUser("user2").getId();
        Long user3 = saveUser("user3").getId();
        Long reviewId = insertReview(user1);

        addVote(reviewId, user1, "LIKE");
        addVote(reviewId, user2, "LIKE");
        addVote(reviewId, user3, "LIKE");

        jdbc.update("UPDATE reviews SET useful = 3 WHERE id = ?", reviewId);

        userDBS.deleteUser(user3);
        userDBS.deleteUser(user2);

        //рейтинг был 3 - 2 удалены = 1
        assertEquals(1, getUseful(reviewId));
    }

    private void addVote(Long reviewId, Long userId, String type) {
        jdbc.update("INSERT INTO reviews_votes(review_id, user_id, vote_type) VALUES (?, ?, ?)",
                reviewId, userId, type);
    }

    private int getUseful(Long reviewId) {
        return jdbc.queryForObject("SELECT COALESCE(useful, 0) FROM reviews WHERE id = ?", Integer.class, reviewId);
    }

    private Long insertReview(Long authorId) {
        jdbc.update(
                "INSERT INTO films(name, release_date, duration) VALUES (?, ?, ?)",
                "Тестовый фильм", LocalDate.of(2087, 1, 1), 100);
        Long filmId = jdbc.queryForObject("SELECT MAX(id) FROM films", Long.class);

        jdbc.update(
                "INSERT INTO reviews(content, is_positive, user_id, film_id, useful) VALUES (?, ?, ?, ?, ?)",
                "Отличный фильм", true, authorId, filmId, 0);
        return jdbc.queryForObject("SELECT MAX(id) FROM reviews", Long.class);
    }
}