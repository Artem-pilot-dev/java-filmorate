package ru.yandex.practicum.filmorate.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.yandex.practicum.filmorate.dto.UserRequestDto;
import ru.yandex.practicum.filmorate.dto.UserResponseDto;
import ru.yandex.practicum.filmorate.exception.ValidationException;
import ru.yandex.practicum.filmorate.mapper.UserMapper;
import ru.yandex.practicum.filmorate.model.EventOperation;
import ru.yandex.practicum.filmorate.model.EventType;
import ru.yandex.practicum.filmorate.model.User;
import ru.yandex.practicum.filmorate.storage.UserStorage;

import java.util.List;

@Slf4j
@Service
public class UserService {
    private final UserStorage userStorage;
    private final EventService eventService;

    public UserService(@Qualifier("userDbStorage") UserStorage userStorage, EventService eventService) {
        this.userStorage = userStorage;
        this.eventService = eventService;
    }

    public UserResponseDto createUser(UserRequestDto dto) {
        User user = UserMapper.toUser(dto);
        validateUser(user);
        User savedUser = userStorage.createUser(user);
        return UserMapper.toResponseDto(savedUser);
    }

    public UserResponseDto updateUser(UserRequestDto dto) {
        User user = UserMapper.toUser(dto);
        validateUser(user);
        User updatedUser = userStorage.updateUser(user);
        return UserMapper.toResponseDto(updatedUser);
    }

    public void deleteUser(Long userId) {
        userStorage.deleteUser(userId);
        log.info("Удалён пользователь с id={}", userId);
    }

    private User getStoredUserById(Long userId) {
        return userStorage.getUserById(userId);
    }

    public UserResponseDto getUserById(Long userId) {
        log.debug("Запрошен пользователь id={}", userId);
        User user = userStorage.getUserById(userId);
        return UserMapper.toResponseDto(user);
    }

    public List<UserResponseDto> getAllUsers() {
        log.debug("Запрошен список всех пользователей");
        List<User> listOfUsers = userStorage.getAllUsers();
        return listOfUsers.stream().map(UserMapper::toResponseDto).toList();
    }

    public List<UserResponseDto> getFriends(Long userId) {
        log.debug("Запрошен список друзей пользователя id={}", userId);
        return getStoredUserById(userId).getFriends().stream()
                .map(id -> UserMapper.toResponseDto(getStoredUserById(id)))
                .toList();
    }

    public List<UserResponseDto> getCommonFriends(Long userId, Long otherId) {
        log.debug("Запрошены общие друзья пользователей {} и {}", userId, otherId);
        User user = getStoredUserById(userId);
        User otherUser = getStoredUserById(otherId);
        return user.getFriends().stream()
                .filter(id -> otherUser.getFriends().contains(id))
                .map(id -> UserMapper.toResponseDto(getStoredUserById(id)))
                .toList();
    }

    @Transactional
    public UserResponseDto addFriend(Long userId, Long friendId) {
        getStoredUserById(userId);
        getStoredUserById(friendId);
        boolean existFriendShip = userStorage.checkFriendshipExists(userId, friendId);

        if (!existFriendShip) {
            userStorage.addFriend(userId, friendId);
            eventService.addEvent(userId, friendId, EventType.FRIEND, EventOperation.ADD);
        }

        log.info("Запрос на добавление друга выполнен: userId={}, friendId={}", userId, friendId);
        return UserMapper.toResponseDto(getStoredUserById(userId));
    }

    @Transactional
    public UserResponseDto removeFriend(Long userId, Long friendId) {
        getStoredUserById(userId);
        getStoredUserById(friendId);
        boolean existFriendShip = userStorage.checkFriendshipExists(userId, friendId);

        if (existFriendShip) {
            userStorage.removeFriend(userId, friendId);
            eventService.addEvent(userId, friendId, EventType.FRIEND, EventOperation.REMOVE);
        }

        log.info("Запрос на удаление друга выполнен: userId={}, friendId={}", userId, friendId);
        return UserMapper.toResponseDto(getStoredUserById(userId));
    }

    private void validateUser(User user) {
        if (user.getLogin() == null || user.getLogin().isBlank() || user.getLogin().contains(" ")) {
            log.warn("Логин пользователя с id {} пустой или содержит пробелы", user.getId());
            throw new ValidationException("Логин не должен быть пустым или содержать пробелы");
        }
        if (user.getName() == null || user.getName().isBlank()) {
            user.setName(user.getLogin());
        }
    }
}