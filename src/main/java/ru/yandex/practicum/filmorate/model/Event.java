package ru.yandex.practicum.filmorate.model;

import java.time.LocalDateTime;
import lombok.Data;


@Data
public class Event {
    private Long id;
    private Long id_user;
    private Long id_entity;
    private EventType event_type;
    private EventOperation operation;
    private LocalDateTime event_time;
}