package koda.movie.demo.auth.dtos;

public record TokenResponse(
    String accessToken,
    String tokenType,
    long expiresIn) {

  @Override
  public String toString() {
    return "TokenResponse[hidden]";
  }
}
