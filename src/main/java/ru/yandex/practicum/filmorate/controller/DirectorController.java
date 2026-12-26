package ru.yandex.practicum.filmorate.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestBody;
import ru.yandex.practicum.filmorate.dto.DirectorCreateDto;
import ru.yandex.practicum.filmorate.dto.DirectorResponseDto;
import ru.yandex.practicum.filmorate.dto.DirectorUpdateDto;
import ru.yandex.practicum.filmorate.service.DirectorService;

import java.util.List;

@RequiredArgsConstructor
@RestController
@RequestMapping("/directors")
public class DirectorController {
    private final DirectorService directorService;

    @GetMapping
    public ResponseEntity<List<DirectorResponseDto>> getAllDirectors() {
        return ResponseEntity.ok(directorService.getAllDirectors());
    }

    @GetMapping("/{id}")
    public ResponseEntity<DirectorResponseDto> getDirectorById(@PathVariable Long id) {
        return ResponseEntity.ok(directorService.getDirectorById(id));
    }

    @PostMapping
    public ResponseEntity<DirectorResponseDto> createDirector(@RequestBody @Valid DirectorCreateDto dto) {
        return ResponseEntity.status(HttpStatus.CREATED).body(directorService.createDirector(dto));
    }

    @PutMapping
    public ResponseEntity<DirectorResponseDto> updateDirector(@RequestBody @Valid DirectorUpdateDto dto) {
        return ResponseEntity.ok(directorService.updateDirector(dto));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteDirector(@PathVariable Long id) {
        directorService.deleteDirector(id);
        return ResponseEntity.noContent().build();
    }

}
