package ru.yandex.practicum.filmorate.dao.mapper;

import org.springframework.jdbc.core.RowMapper;
import ru.yandex.practicum.filmorate.model.Film;
import ru.yandex.practicum.filmorate.model.Mpa;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.LocalDate;

public class FilmRowMapper implements RowMapper<Film> {

    @Override
    public Film mapRow(ResultSet rs, int rowNum) throws SQLException {
        Film film = new Film();
        film.setName(rs.getString("name"));
        film.setDescription(rs.getString("description"));
        film.setReleaseDate(rs.getObject("release_date", LocalDate.class));
        film.setDuration(rs.getInt("duration"));
        film.setId(rs.getLong("id"));
        Integer ratingId = rs.getObject("rating_id", Integer.class);
        if (ratingId != null) {
            Mpa mpa = new Mpa();
            mpa.setId(ratingId);
            mpa.setName(rs.getString("rating_code"));
            film.setMpa(mpa);
        }
        return film;
    }
}
