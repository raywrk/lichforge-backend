package wrathbrasil.dto;

public record LoginRequestDTO (String email, String password, String captchaToken){}
