package ru.yandex.practicum.filmorate.dao;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.filmorate.dao.mapper.UserRowMapper;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.exception.ValidationException;
import ru.yandex.practicum.filmorate.model.User;
import ru.yandex.practicum.filmorate.storage.UserStorage;

import java.sql.PreparedStatement;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Repository("userDbStorage")
public class UserDbStorage implements UserStorage {
    private final JdbcTemplate jdbc;
    private static final UserRowMapper USER_ROW_MAPPER = new UserRowMapper();

    public UserDbStorage(JdbcTemplate jdbcTemplate) {
        this.jdbc = jdbcTemplate;
    }

    @Override
    public User createUser(User user) {
        String sql = """
                INSERT INTO users(email, login, name, birthday)
                VALUES(?,?,?,?)
                """;
        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(sql, new String[]{"ID"});
            statement.setString(1, user.getEmail());
            statement.setString(2, user.getLogin());
            statement.setString(3, user.getName());
            statement.setObject(4, user.getBirthday());
            return statement;
        }, keyHolder);
        Number id = keyHolder.getKey();
        if (id == null) {
            throw new IllegalStateException("База данных не вернула ID пользователя");
        }
        user.setId(id.longValue());
        return user;
    }

    @Override
    public User getUserById(Long userId) {
        String sql = """
                SELECT id, email, login, name, birthday
                FROM users
                WHERE id = ?
                """;
        User user = jdbc.query(sql, USER_ROW_MAPPER, userId)
                .stream().findFirst()
                .orElseThrow(() -> new NotFoundException("Пользователь с ID " + userId + " не найден"));
        loadFriends(List.of(user));
        return user;
    }

    @Override
    public List<User> getAllUsers() {
        String sql = """
                SELECT id, email, login, name, birthday
                FROM users
                ORDER BY id
                """;

        List<User> users = jdbc.query(sql, USER_ROW_MAPPER);
        loadFriends(users);
        return users;
    }

    @Override
    public User updateUser(User user) {
        if (user.getId() == null) {
            throw new ValidationException("ID пользователя не указан");
        }
        String sql = """
                UPDATE users
                SET email = ?, login = ?, name = ?, birthday = ?
                WHERE id = ?
                """;
        int updateRows = jdbc.update(sql,
                user.getEmail(),
                user.getLogin(),
                user.getName(),
                user.getBirthday(),
                user.getId());
        if (updateRows == 0) {
            throw new NotFoundException("Пользователь с ID " + user.getId() + " не найден");
        }
        return getUserById(user.getId());
    }

    @Override
    @Transactional
    public void deleteUser(Long userId) {
        String sqlUserReview = "SELECT review_id FROM reviews_votes WHERE user_id = ?";
        String sqlDeleteUser = "DELETE FROM users WHERE id = ?";

        List<Long> reviewsId = jdbc.queryForList(sqlUserReview, Long.class, userId);

        int deleteRows = jdbc.update(sqlDeleteUser, userId);

        if (deleteRows == 0) {
            throw new NotFoundException("Пользователь с ID " + userId + " не найден");
        }

        String sqlUpdateUseful = """
                UPDATE reviews
                SET useful = (SELECT COALESCE(SUM(CASE
                            WHEN vote_type = 'LIKE' THEN 1
                            WHEN vote_type = 'DISLIKE' THEN -1
                            ELSE 0 END), 0)
                    FROM reviews_votes
                    WHERE review_id = ?)WHERE id = ?""";
        for (Long reviewId : reviewsId) {
            jdbc.update(sqlUpdateUseful, reviewId, reviewId);
        }
    }

    @Override
    @Transactional
    public void addFriend(Long userId, Long friendId) {
        lockFriendshipUsers(userId, friendId);
        String insertSql = """
                MERGE INTO friendships(sender_id, receiver_id, status)
                KEY (sender_id, receiver_id)
                VALUES (?, ?, 'PENDING')
                """;
        jdbc.update(insertSql, userId, friendId);

        String confirmedSql = """
                  UPDATE friendships
                  SET status = 'CONFIRMED'
                  WHERE ((sender_id = ? AND receiver_id = ?) OR (sender_id = ? AND receiver_id = ?))
                  AND EXISTS (
                  SELECT 1 FROM friendships
                  WHERE sender_id = ? AND receiver_id = ?
                  )
                """;
        jdbc.update(confirmedSql, userId, friendId,
                friendId, userId,
                friendId, userId);
    }

    @Override
    @Transactional
    public void removeFriend(Long userId, Long friendId) {
        lockFriendshipUsers(userId, friendId);
        String deleteSql = """
                DELETE FROM friendships
                WHERE sender_id = ? AND receiver_id = ?
                """;
        jdbc.update(deleteSql, userId, friendId);
        String updateStatusSql = """
                UPDATE friendships
                SET status = 'PENDING'
                WHERE sender_id = ? AND receiver_id = ?
                """;
        jdbc.update(updateStatusSql, friendId, userId);
    }

    private void lockFriendshipUsers(Long userId, Long friendId) {
        List<Long> ids = jdbc.queryForList("""
                SELECT id FROM users
                WHERE id IN (?, ?)
                ORDER BY id
                FOR UPDATE
                """, Long.class, userId, friendId);

        if (!ids.contains(userId) || !ids.contains(friendId)) {
            throw new NotFoundException("Один из пользователей не найден");
        }
    }

    private void loadFriends(List<User> users) {
        if (users.isEmpty()) {
            return;
        }
        Map<Long, User> usersById = new HashMap<>();
        for (User user : users) {
            usersById.put(user.getId(), user);
        }
        String placeholders = String.join(", ",
                Collections.nCopies(usersById.size(), "?"));

        String sql = """
                SELECT sender_id, receiver_id
                FROM friendships
                WHERE sender_id IN (%s)
                """.formatted(placeholders);

        jdbc.query(sql, rs -> {
            User user = usersById.get(rs.getLong("sender_id"));
            user.getFriends().add(rs.getLong("receiver_id"));
        }, usersById.keySet().toArray());
    }

    @Override
    public boolean checkFriendshipExists(Long userId, Long friendId) {
        lockFriendshipUsers(userId, friendId);
        String sql = """
                SELECT COUNT(*)
                FROM friendships
                WHERE sender_id = ? AND receiver_id = ?
                """;
        Integer count = jdbc.queryForObject(sql, Integer.class, userId, friendId);
        return count != null && count > 0;
    }
}