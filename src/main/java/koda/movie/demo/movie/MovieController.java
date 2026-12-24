package koda.movie.demo.movie;

import java.net.URI;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/movies")
@RequiredArgsConstructor
public class MovieController {

  private final MovieService movieService;

  @PostMapping
  public ResponseEntity<MovieResponse> create(@Valid @RequestBody MovieRequest request) {
    MovieResponse created = movieService.create(request);
    URI location = ServletUriComponentsBuilder.fromCurrentRequest()
        .path("/{id}")
        .buildAndExpand(created.id())
        .toUri();
    return ResponseEntity.created(location).body(created);
  }

  @GetMapping
  public ResponseEntity<Page<MovieResponse>> findAll(
      @RequestParam(required = false) String title,
      @RequestParam(required = false) String genre,
      @RequestParam(required = false) Boolean isActive,
      @PageableDefault(size = 10, sort = "title", direction = Sort.Direction.ASC) Pageable pageable) {
    return ResponseEntity.ok(movieService.findAll(title, genre, isActive, pageable));
  }

  @GetMapping("/{id}")
  public ResponseEntity<MovieResponse> findById(@PathVariable Long id) {
    return ResponseEntity.ok(movieService.findById(id));
  }

  @PutMapping("/{id}")
  public ResponseEntity<MovieResponse> update(
      @PathVariable Long id,
      @Valid @RequestBody MovieRequest request) {
    return ResponseEntity.ok(movieService.update(id, request));
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> delete(@PathVariable Long id) {
    movieService.delete(id);
    return ResponseEntity.noContent().build();
  }
}
