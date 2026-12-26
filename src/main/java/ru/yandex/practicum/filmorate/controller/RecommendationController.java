package ru.yandex.practicum.filmorate.controller;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import ru.yandex.practicum.filmorate.dto.FilmResponseDto;
import ru.yandex.practicum.filmorate.service.FilmService;

import java.util.List;

@RestController
@RequestMapping("/users")
@RequiredArgsConstructor
public class RecommendationController {
    private final FilmService filmService;

    @GetMapping("/{id}/recommendations")
    public ResponseEntity<List<FilmResponseDto>> getRecommendations(
            @PathVariable Long id) {
        return ResponseEntity.ok(filmService.getRecommendations(id));
    }
}