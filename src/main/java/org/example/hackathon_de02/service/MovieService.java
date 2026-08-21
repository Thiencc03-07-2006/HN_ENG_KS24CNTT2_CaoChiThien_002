package org.example.hackathon_de02.service;

import lombok.RequiredArgsConstructor;
import org.example.hackathon_de02.model.entity.Genre;
import org.example.hackathon_de02.model.entity.Movie;
import org.example.hackathon_de02.repository.GenreRepository;
import org.example.hackathon_de02.repository.MovieRepository;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class MovieService {
    private final MovieRepository movieRepository;
    private final GenreRepository genreRepository;

    @Tool(name = "Tìm phim theo tên phim")
    public List<Movie> searchMoviesByName(@ToolParam(description = "Tên phim cần tìm") String keyword) {
        return movieRepository.findAllByNameNotIgnoreCase(keyword);
    }

    @Tool(name="Tìm phim theo thể loại")
    public List<Movie> searchMoviesByGenre(@ToolParam(description = "Thể loại phim cần tìm") String keyword) {
        Genre genre=genreRepository.findByNameNotIgnoreCase(keyword);
        return movieRepository.findAllByGenre(genre);
    }

}
