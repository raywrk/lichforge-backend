package lichforge.dto;

/** Dados da área de indicação do jogador logado. */
public record ReferralMeResponse(
        String code,
        int vipDays,
        long confirmedCount,
        long earnedVipDays
) {
}
