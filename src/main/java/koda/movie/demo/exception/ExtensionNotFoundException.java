package koda.movie.demo.exception;

public class ExtensionNotFoundException extends RuntimeException {
  public ExtensionNotFoundException() {
    super("Pengajuan perpanjangan tidak ditemukan");
  }
}
