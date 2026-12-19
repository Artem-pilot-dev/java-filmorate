package ru.yandex.practicum.filmorate.dao.mapper;

import org.springframework.jdbc.core.RowMapper;
import ru.yandex.practicum.filmorate.model.Event;
import ru.yandex.practicum.filmorate.model.EventOperation;
import ru.yandex.practicum.filmorate.model.EventType;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDateTime;


public class EventRowMapper implements RowMapper<Event> {
    @Override
    public Event mapRow(ResultSet rs, int rowNum) throws SQLException {
        Event event = new Event();
        event.setId(rs.getLong("id"));
        event.setId_user(rs.getLong("id_user"));
        event.setId_entity(rs.getLong("id_entity"));
        event.setEvent_type(EventType.valueOf(rs.getString("event_type")));
        event.setOperation(EventOperation.valueOf(rs.getString("operation")));
        event.setEvent_time(rs.getObject("event_time", LocalDateTime.class));
        return event;
    }
}