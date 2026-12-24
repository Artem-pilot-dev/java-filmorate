package ru.yandex.practicum.filmorate.storage;

import ru.yandex.practicum.filmorate.model.Event;
import java.util.List;

public interface EventStorage {

    Long addFeed(Event event);

    List<Event> getFeedByUserId(Long userId);
}