package wrathbrasil.dto;
import lombok.Data;

import java.time.LocalDate;

@Data
public class RegisterRequest {
    String username;
    String password;
    String passwordPlain;
    String email;
    String fullName;
    LocalDate birthDate;
    String captchaToken;
}
