    package ru.yandex.practicum.filmorate.controller;

    import org.springframework.http.ResponseEntity;
    import org.springframework.web.bind.annotation.GetMapping;
    import org.springframework.web.bind.annotation.PathVariable;
    import org.springframework.web.bind.annotation.RequestMapping;
    import org.springframework.web.bind.annotation.RestController;
    import ru.yandex.practicum.filmorate.dto.GenreResponseDto;
    import ru.yandex.practicum.filmorate.service.GenreService;

    import java.util.List;

    @RestController
    @RequestMapping("/genres")
    public class GenreController {
        private final GenreService genreService;

        public GenreController(GenreService genreService) {
            this.genreService = genreService;
        }
        @GetMapping
        public ResponseEntity<List<GenreResponseDto>> getAllGenres(){
            return ResponseEntity.ok(genreService.getAllGenres());
        }

        @GetMapping("/{id}")
        public ResponseEntity<GenreResponseDto> getGenreById(@PathVariable("id")Integer id){
            return ResponseEntity.ok(genreService.getGenreById(id));
        }
    }
