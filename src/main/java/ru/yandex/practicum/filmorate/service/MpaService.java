package ru.yandex.practicum.filmorate.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import ru.yandex.practicum.filmorate.dao.MpaDbStorage;
import ru.yandex.practicum.filmorate.dto.MpaResponseDto;
import ru.yandex.practicum.filmorate.model.Mpa;

import java.util.List;

@Slf4j
@Service
public class MpaService {
    private final MpaDbStorage mpaDBS;

    public MpaService(MpaDbStorage mpaDBS) {
        this.mpaDBS = mpaDBS;
    }

    public List<MpaResponseDto> getAllMpa() {
        log.debug("Запрошен список рейтингов MPA");
        return mpaDBS.getAllMpa().stream().map(this::toResponseDto).toList();
    }

    public MpaResponseDto getMpaById(Integer id) {
        log.debug("Запрошен рейтинг MPA id={}", id);
        return toResponseDto(mpaDBS.getMpaById(id));
    }

    private MpaResponseDto toResponseDto(Mpa mpa) {
        return new MpaResponseDto(mpa.getId(), mpa.getName());
    }
}
