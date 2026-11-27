package lichforge.dto;

/** Aceita `email` (clients antigos) ou `username` (front atual) como identificador. */
public record LoginRequestDTO(String email, String username, String password, String captchaToken) {
    public String login() {
        return email != null && !email.isBlank() ? email : username;
    }
}
