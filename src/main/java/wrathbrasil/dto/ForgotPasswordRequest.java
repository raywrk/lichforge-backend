package wrathbrasil.dto;

public class ForgotPasswordRequest {
    private String email;
    private String captchaToken;

    public ForgotPasswordRequest() {
    }

    public ForgotPasswordRequest(String email, String captchaToken) {
        this.email = email;
        this.captchaToken = captchaToken;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getCaptchaToken() {
        return captchaToken;
    }

    public void setCaptchaToken(String captchaToken) {
        this.captchaToken = captchaToken;
    }
}
