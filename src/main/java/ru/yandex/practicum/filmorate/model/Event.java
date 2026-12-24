package ru.yandex.practicum.filmorate.model;

import java.time.LocalDateTime;
import lombok.Data;


@Data
public class Event {
    private Long id;
    private Long idUser;
    private Long idEntity;
    private EventType eventType;
    private EventOperation operation;
    private LocalDateTime eventTime;
}