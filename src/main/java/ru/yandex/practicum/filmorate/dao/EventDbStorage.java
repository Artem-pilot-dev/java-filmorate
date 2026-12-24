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
        String sql =
            " SELECT id, id_user, id_entity, event_type, operation, event_time " +
            " FROM events " +
            " WHERE id_user = ? " +
            " ORDER BY event_time, id";
        return jdbc.query(sql, EVENT_ROW_MAPPER, userId);
    }

    @Override
    public Long addFeed(Event event) {
        String sql =
                "INSERT INTO events(id_user, id_entity, event_type, operation, event_time) " +
                "VALUES (?, ?, ?, ?, ?)";

        KeyHolder keyHolder = new GeneratedKeyHolder();
        jdbc.update(connection -> {
            PreparedStatement statement = connection.prepareStatement(sql, new String[]{"ID"});
            statement.setLong(1, event.getIdUser());
            statement.setLong(2, event.getIdEntity());
            statement.setString(3, event.getEventType().name());
            statement.setString(4, event.getOperation().name());
            statement.setObject(5, event.getEventTime());
            return statement;
        }, keyHolder);
        Number key = keyHolder.getKey();
        return key != null ? key.longValue() : null;
    }
}