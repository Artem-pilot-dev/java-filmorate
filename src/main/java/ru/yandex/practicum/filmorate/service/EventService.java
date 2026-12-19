package ru.yandex.practicum.filmorate.service;

import org.springframework.stereotype.Service;
import ru.yandex.practicum.filmorate.model.Event;
import ru.yandex.practicum.filmorate.model.EventOperation;
import ru.yandex.practicum.filmorate.model.EventType;
import ru.yandex.practicum.filmorate.storage.EventStorage;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class EventService {
    private final EventStorage eventStorage;

    public EventService(EventStorage eventStorage) {
        this.eventStorage = eventStorage;
    }

    public List<Event> getFeedByUserId(Long userId) {
        return eventStorage.getFeedByUserId(userId);
    }

    public void addEvent(Long userId, Long entityId, EventType eventType, EventOperation operation) {
        Event event = new Event();
        event.setId_user(userId);
        event.setId_entity(entityId);
        event.setEvent_type(eventType);
        event.setOperation(operation);
        event.setEvent_time(LocalDateTime.now());
        eventStorage.addFeed(event);
    }
}