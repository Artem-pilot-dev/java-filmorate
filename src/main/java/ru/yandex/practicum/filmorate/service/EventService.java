package ru.yandex.practicum.filmorate.service;

import org.springframework.stereotype.Service;
import ru.yandex.practicum.filmorate.dto.EventResponseDto;
import ru.yandex.practicum.filmorate.mapper.EventMapper;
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

    public List<EventResponseDto> getFeedByUserId(Long userId) {
        return eventStorage.getFeedByUserId(userId).stream()
                .map(EventMapper::toResponseDto)
                .toList();
    }

    public void addEvent(Long userId, Long entityId, EventType eventType, EventOperation operation) {
        Event event = new Event();
        event.setIdUser(userId);
        event.setIdEntity(entityId);
        event.setEventType(eventType);
        event.setOperation(operation);
        event.setEventTime(LocalDateTime.now());
        eventStorage.addFeed(event);
    }
}