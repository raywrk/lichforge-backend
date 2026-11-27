package lichforge.dto;

/** Resultado da checagem de um código ?ref= colado no cadastro. */
public record ReferralValidateResponse(boolean valid, String code) {
}
