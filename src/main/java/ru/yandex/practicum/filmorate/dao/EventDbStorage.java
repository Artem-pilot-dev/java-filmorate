package ru.yandex.practicum.filmorate.dao;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Repository;
import ru.yandex.practicum.filmorate.dao.mapper.EventRowMapper;
import ru.yandex.practicum.filmorate.model.Event;
import ru.yandex.practicum.filmorate.storage.EventStorage;
import java.sql.PreparedStatement;
import java.util.List;


@Repository("eventDbStorage")
public class EventDbStorage implements EventStorage {
    private final JdbcTemplate jdbc;
    private static final EventRowMapper EVENT_ROW_MAPPER = new EventRowMapper();

    public EventDbStorage(JdbcTemplate jdbcTemplate) {
        this.jdbc = jdbcTemplate;
    }

    @Override
    public List<Event> getFeedByUserId(Long userId) {
        String SELECT_USER_FEED =
            " SELECT id, id_user, id_entity, event_type, operation, event_time " +
            " FROM events " +
            " WHERE id_user = ? ";
        return jdbc.query(SELECT_USER_FEED, EVENT_ROW_MAPPER, userId);
    }

    @Override
    public Long addFeed(Event event) {
        String SQL_ADD_FEED =
                "INSERT INTO events(id_user, id_entity, event_type, operation, event_time) " +
                "VALUES (?, ?, ?, ?, ?)";

        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(SQL_ADD_FEED, new String[]{"ID"});
            statement.setLong(1, event.getId_user());
            statement.setLong(2, event.getId_entity());
            statement.setString(3, event.getEvent_type().name());
            statement.setString(4, event.getOperation().name());
            statement.setObject(5, event.getEvent_time());
            return statement;
        }, keyHolder);
        Number key = keyHolder.getKey();
        return key != null ? key.longValue() : null;
    }

}