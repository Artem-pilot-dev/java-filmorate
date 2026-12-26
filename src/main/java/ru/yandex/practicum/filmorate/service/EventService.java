package ru.yandex.practicum.filmorate.service;

import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import ru.yandex.practicum.filmorate.dto.EventResponseDto;
import ru.yandex.practicum.filmorate.mapper.EventMapper;
import ru.yandex.practicum.filmorate.model.Event;
import ru.yandex.practicum.filmorate.model.EventOperation;
import ru.yandex.practicum.filmorate.model.EventType;
import ru.yandex.practicum.filmorate.storage.EventStorage;
import ru.yandex.practicum.filmorate.storage.UserStorage;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;


@Service
public class EventService {
    private final EventStorage eventStorage;
    private final UserStorage userStorage;

    public EventService(EventStorage eventStorage, @Qualifier("userDbStorage") UserStorage userStorage) {
        this.eventStorage = eventStorage;
        this.userStorage = userStorage;
    }

    public List<EventResponseDto> getFeedByUserId(Long userId) {
        userStorage.getUserById(userId);
        List<Event> userEvents = eventStorage.getFeedByUserId(userId);
        if (userEvents.isEmpty())
            return Collections.emptyList();
        return userEvents.stream()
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