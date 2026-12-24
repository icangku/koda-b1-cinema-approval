package koda.movie.demo.cinema;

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
@RequestMapping("/api/cinemas")
@RequiredArgsConstructor
public class CinemaController {

  private final CinemaService cinemaService;

  @PostMapping
  public ResponseEntity<CinemaResponse> create(@Valid @RequestBody CinemaRequest request) {
    CinemaResponse created = cinemaService.create(request);
    URI location = ServletUriComponentsBuilder.fromCurrentRequest()
        .path("/{id}")
        .buildAndExpand(created.id())
        .toUri();
    return ResponseEntity.created(location).body(created);
  }

  @GetMapping
  public ResponseEntity<Page<CinemaResponse>> findAll(
      @RequestParam(required = false) String search,
      @RequestParam(required = false) String city,
      @PageableDefault(size = 10, sort = "id", direction = Sort.Direction.ASC) Pageable pageable) {
    return ResponseEntity.ok(cinemaService.findAll(search, city, pageable));
  }

  @GetMapping("/{id}")
  public ResponseEntity<CinemaResponse> findById(@PathVariable Long id) {
    return ResponseEntity.ok(cinemaService.findById(id));
  }

  @PutMapping("/{id}")
  public ResponseEntity<CinemaResponse> update(
      @PathVariable Long id,
      @Valid @RequestBody CinemaRequest request) {
    return ResponseEntity.ok(cinemaService.update(id, request));
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> delete(@PathVariable Long id) {
    cinemaService.delete(id);
    return ResponseEntity.noContent().build();
  }
}