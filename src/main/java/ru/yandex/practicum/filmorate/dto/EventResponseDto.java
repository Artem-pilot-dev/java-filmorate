package ru.yandex.practicum.filmorate.dto;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import ru.yandex.practicum.filmorate.mapper.EpochMillisLocalDateTimeSerializer;
import java.time.LocalDateTime;


@Data
@NoArgsConstructor
@AllArgsConstructor
public class EventResponseDto {
    private Long eventId;
    private Long userId;
    private Long entityId;
    private String eventType;
    private String operation;
    @JsonSerialize(using = EpochMillisLocalDateTimeSerializer.class)
    private LocalDateTime timestamp;
}