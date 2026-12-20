package ru.yandex.practicum.filmorate;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.jdbc.JdbcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import ru.yandex.practicum.filmorate.controller.DirectorController;
import ru.yandex.practicum.filmorate.dao.DirectorDbStorage;
import ru.yandex.practicum.filmorate.dto.DirectorCreateDto;
import ru.yandex.practicum.filmorate.dto.DirectorResponseDto;
import ru.yandex.practicum.filmorate.dto.DirectorUpdateDto;
import ru.yandex.practicum.filmorate.exception.NotFoundException;
import ru.yandex.practicum.filmorate.service.DirectorService;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

@JdbcTest
@Import({DirectorController.class, DirectorService.class, DirectorDbStorage.class})
public class DirectorControllerTest {
    @Autowired
    private DirectorController directorController;
    @Autowired
    private JdbcTemplate jdbc;
    private DirectorCreateDto createDto;
    private DirectorUpdateDto updateDto;
    private Validator validator;
    private static final Long TEST_DIRECTOR_ID = 125L;
    private static final Long TEST_DIRECTOR_ID_INCORRECT = -10L;
    private static final Long TEST_DIRECTOR_ID_ZERO = 0L;
    private static final String TEST_DIRECTOR_NAME_ONE = "Гай Ричи";
    private static final String TEST_DIRECTOR_NAME_TWO = "Квентин Тарантино";

    @BeforeEach
    public void prepareTestData() {
        validator = Validation.buildDefaultValidatorFactory().getValidator();
        createDto = new DirectorCreateDto();
        createDto.setName(TEST_DIRECTOR_NAME_ONE);
        updateDto = new DirectorUpdateDto();
        updateDto.setId(TEST_DIRECTOR_ID);
        updateDto.setName(TEST_DIRECTOR_NAME_TWO);
    }

    @Test
    void shouldCreateDirector() {
        ResponseEntity<DirectorResponseDto> responseDto = directorController.createDirector(createDto);
        assertEquals(HttpStatus.CREATED, responseDto.getStatusCode());
        DirectorResponseDto body = responseDto.getBody();
        assertNotNull(body);
        assertNotNull(body);
        assertEquals(createDto.getName(), responseDto.getBody().getName());
        String sql = """
                SELECT name
                FROM directors
                WHERE id = ?""";
        String directorName = jdbc.queryForObject(sql, String.class, responseDto.getBody().getId());
        assertEquals(createDto.getName(), directorName);
    }

    @Test
    void shouldRejectDirectorWithNullName() {
        createDto.setName(null);
        Set<ConstraintViolation<DirectorCreateDto>> violations = validator.validate(createDto);
        assertEquals(1, violations.size());
        ConstraintViolation<DirectorCreateDto> violation = violations.iterator().next();
        String objectField = violation.getPropertyPath().toString();
        assertEquals("name", objectField);
    }

    @Test
    void shouldRejectDirectorWithEmptyName() {
        createDto.setName("");
        Set<ConstraintViolation<DirectorCreateDto>> violations = validator.validate(createDto);
        assertEquals(1, violations.size());
        ConstraintViolation<DirectorCreateDto> violation = violations.iterator().next();
        String propertyPath = violation.getPropertyPath().toString();
        assertEquals("name", propertyPath);
    }

    @Test
    void shouldRejectDirectorWithBlankName() {
        createDto.setName(" ");
        Set<ConstraintViolation<DirectorCreateDto>> violations = validator.validate(createDto);
        assertEquals(1, violations.size());
        ConstraintViolation<DirectorCreateDto> violation = violations.iterator().next();
        String propertyPath = violation.getPropertyPath().toString();
        assertEquals("name", propertyPath);
    }

    @Test
    void shouldGetAllDirectors() {
        List<String> namesDirector = List.of(TEST_DIRECTOR_NAME_ONE, TEST_DIRECTOR_NAME_TWO);
        String sql = """
                INSERT INTO directors (name)
                VALUES (?),(?)""";
        int count = jdbc.update(sql, namesDirector.toArray());
        ResponseEntity<List<DirectorResponseDto>> directors = directorController.getAllDirectors();

        assertEquals(2, count);
        assertEquals(HttpStatus.OK, directors.getStatusCode());
        assertNotNull(directors.getBody());

        List<String> listDirectors = directors.getBody().stream().map(DirectorResponseDto::getName).toList();
        assertTrue(listDirectors.containsAll(namesDirector));
        assertEquals(namesDirector.size(), listDirectors.size());
        assertTrue(directors.getBody().stream()
                .allMatch(director -> director.getId() != null));
    }

    @Test
    void shouldGetDirectorById() {
        String sql = """
                INSERT INTO directors (id, name)
                VALUES (?,?)""";
        jdbc.update(sql, TEST_DIRECTOR_ID, TEST_DIRECTOR_NAME_ONE);
        ResponseEntity<DirectorResponseDto> director = directorController.getDirectorById(TEST_DIRECTOR_ID);
        assertNotNull(director.getBody());
        assertEquals(HttpStatus.OK, director.getStatusCode());
        assertEquals(TEST_DIRECTOR_ID, director.getBody().getId());
        assertEquals(TEST_DIRECTOR_NAME_ONE, director.getBody().getName());
    }

    @Test
    void shouldReturnNotFoundWhenDirectorDoesNotExist() {
        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> directorController.getDirectorById(TEST_DIRECTOR_ID));
        assertEquals("Режиссер с id " + TEST_DIRECTOR_ID + " не найден", ex.getMessage());
    }

    @Test
    void shouldUpdateDirector() {
        String sql = """
                INSERT INTO directors (id,name)
                VALUES (?,?)""";
        jdbc.update(sql, TEST_DIRECTOR_ID, TEST_DIRECTOR_NAME_ONE);
        updateDto.setName(TEST_DIRECTOR_NAME_TWO);
        ResponseEntity<DirectorResponseDto> responseDirector = directorController.updateDirector(updateDto);
        String updated = """
                SELECT name
                FROM directors
                WHERE id = ?
                """;
        String updatedName = jdbc.queryForObject(updated, String.class, TEST_DIRECTOR_ID);
        assertEquals(TEST_DIRECTOR_NAME_TWO, updatedName);
        assertEquals(HttpStatus.OK, responseDirector.getStatusCode());
        assertNotNull(responseDirector.getBody());
        assertEquals(TEST_DIRECTOR_ID, responseDirector.getBody().getId());
        assertEquals(TEST_DIRECTOR_NAME_TWO, responseDirector.getBody().getName());
    }

    @Test
    void shouldRejectUpdateWithoutId() {
        updateDto.setName(TEST_DIRECTOR_NAME_ONE);
        updateDto.setId(null);
        Set<ConstraintViolation<DirectorUpdateDto>> violations = validator.validate(updateDto);
        assertEquals(1, violations.size());
        ConstraintViolation<DirectorUpdateDto> violation = violations.iterator().next();
        assertEquals("id", violation.getPropertyPath().toString());
        assertNull(violation.getInvalidValue());
    }

    @Test
    void shouldRejectUpdateWithNegativeId() {
        updateDto.setName(TEST_DIRECTOR_NAME_ONE);
        updateDto.setId(TEST_DIRECTOR_ID_INCORRECT);
        Set<ConstraintViolation<DirectorUpdateDto>> violations = validator.validate(updateDto);
        assertEquals(1, violations.size());
        ConstraintViolation<DirectorUpdateDto> violation = violations.iterator().next();
        assertEquals("id", violation.getPropertyPath().toString());
        assertEquals(TEST_DIRECTOR_ID_INCORRECT, violation.getInvalidValue());
        assertEquals(Positive.class, violation.getConstraintDescriptor()
                .getAnnotation().annotationType());
    }

    @Test
    void shouldRejectUpdateWithZeroId() {
        updateDto.setName(TEST_DIRECTOR_NAME_ONE);
        updateDto.setId(TEST_DIRECTOR_ID_ZERO);
        Set<ConstraintViolation<DirectorUpdateDto>> violations = validator.validate(updateDto);
        assertEquals(1, violations.size());
        ConstraintViolation<DirectorUpdateDto> violation = violations.iterator().next();
        assertEquals("id", violation.getPropertyPath().toString());
        assertEquals(TEST_DIRECTOR_ID_ZERO, violation.getInvalidValue());
        assertEquals(Positive.class, violation.getConstraintDescriptor()
                .getAnnotation().annotationType());
    }

    @Test
    void shouldRejectUpdateWithBlankName() {
        updateDto.setName(" ");
        updateDto.setId(TEST_DIRECTOR_ID);
        Set<ConstraintViolation<DirectorUpdateDto>> violations = validator.validate(updateDto);
        assertEquals(1, violations.size());
        ConstraintViolation<DirectorUpdateDto> violation = violations.iterator().next();
        assertEquals("name", violation.getPropertyPath().toString());
        assertEquals(" ", violation.getInvalidValue());
        assertEquals(NotBlank.class, violation.getConstraintDescriptor()
                .getAnnotation().annotationType());
    }

    @Test
    void shouldNotUpdateNonExistingDirector() {
        updateDto.setName(TEST_DIRECTOR_NAME_ONE);
        updateDto.setId(TEST_DIRECTOR_ID);
        NotFoundException ex = assertThrows(NotFoundException.class
                , () -> directorController.updateDirector(updateDto));
        assertEquals("Режиссер с id " + updateDto.getId() + " не найден", ex.getMessage());
    }

    @Test
    void shouldDeleteDirector() {
        String sql = """
                INSERT INTO directors (id,name)
                VALUES (?,?)""";
        jdbc.update(sql, TEST_DIRECTOR_ID, TEST_DIRECTOR_NAME_ONE);
        ResponseEntity<Void> deleted = directorController.deleteDirector(TEST_DIRECTOR_ID);
        assertEquals(HttpStatus.NO_CONTENT, deleted.getStatusCode());
        assertNull(deleted.getBody());
        String selectSql = """
                SELECT COUNT(*)
                FROM directors
                WHERE id = ?""";
        Long count = jdbc.queryForObject(selectSql, Long.class, TEST_DIRECTOR_ID);
        assertEquals(0L, count);
    }

    @Test
    void shouldNotDeleteNonExistingDirector() {
        NotFoundException ex = assertThrows(NotFoundException.class
                , () -> directorController.deleteDirector(TEST_DIRECTOR_ID));
        assertEquals("Режиссер с id " + TEST_DIRECTOR_ID + " не найден", ex.getMessage());
    }
}
