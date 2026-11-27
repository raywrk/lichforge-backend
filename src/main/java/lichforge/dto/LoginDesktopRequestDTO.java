package lichforge.dto;

public record LoginDesktopRequestDTO(String email, String username, String password) {
    public String login() {
        return email != null && !email.isBlank() ? email : username;
    }
}
