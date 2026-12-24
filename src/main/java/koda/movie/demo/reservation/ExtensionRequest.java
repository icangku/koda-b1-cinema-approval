package koda.movie.demo.reservation;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ExtensionRequest(
    @NotBlank(message = "Alasan pengajuan wajib diisi") @Size(max = 255) String reason) {
}
