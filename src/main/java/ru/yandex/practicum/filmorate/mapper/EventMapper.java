package ru.yandex.practicum.filmorate.mapper;


import ru.yandex.practicum.filmorate.dto.EventResponseDto;
import ru.yandex.practicum.filmorate.model.Event;

public class EventMapper {
    public static EventResponseDto toResponseDto(Event event) {
        return new EventResponseDto(
                event.getId(),
                event.getIdUser(),
                event.getIdEntity(),
                event.getEventType().name(),
                event.getOperation().name(),
                event.getEventTime()
        );
    }
}