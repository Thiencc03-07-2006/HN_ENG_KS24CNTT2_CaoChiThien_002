package org.example.hackathon_de02.repository;

import org.example.hackathon_de02.model.entity.Genre;
import org.example.hackathon_de02.model.entity.Movie;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface MovieRepository extends JpaRepository<Movie, Long> {

    List<Movie> findAllByNameNotIgnoreCase(String name);

    List<Movie> findAllByGenre(Genre genre);
}
