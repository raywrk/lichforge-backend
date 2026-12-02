package lichforge.dto;

/** Pacote escolhido na página da conta. A conta vem do token, nunca do corpo. */
public record VipCheckoutRequest(String packageId) {
}
