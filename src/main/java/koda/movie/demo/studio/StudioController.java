package koda.movie.demo.studio;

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
@RequestMapping("/api/studios")
@RequiredArgsConstructor
public class StudioController {

  private final StudioService studioService;

  @PostMapping
  public ResponseEntity<StudioResponse> create(@Valid @RequestBody StudioRequest request) {
    StudioResponse created = studioService.create(request);
    URI location = ServletUriComponentsBuilder.fromCurrentRequest()
        .path("/{id}")
        .buildAndExpand(created.id())
        .toUri();
    return ResponseEntity.created(location).body(created);
  }

  @GetMapping
  public ResponseEntity<Page<StudioResponse>> findAll(
      @RequestParam(required = false) Long cinemaId,
      @RequestParam(required = false) String studioType,
      @PageableDefault(size = 10, sort = "id", direction = Sort.Direction.ASC) Pageable pageable) {
    return ResponseEntity.ok(studioService.findAll(cinemaId, studioType, pageable));
  }

  @GetMapping("/{id}")
  public ResponseEntity<StudioResponse> findById(@PathVariable Long id) {
    return ResponseEntity.ok(studioService.findById(id));
  }

  @PutMapping("/{id}")
  public ResponseEntity<StudioResponse> update(
      @PathVariable Long id,
      @Valid @RequestBody StudioRequest request) {
    return ResponseEntity.ok(studioService.update(id, request));
  }

  @DeleteMapping("/{id}")
  public ResponseEntity<Void> delete(@PathVariable Long id) {
    studioService.delete(id);
    return ResponseEntity.noContent().build();
  }
}