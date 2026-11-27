package lichforge.dto;

/** Mantém os campos antigos (id/name/accountId) e entrega também o resumo esperado pelo front. */
public record LoginResponseDTO(
        Long id,
        String name,
        String token,
        Long accountId,
        AccountSummary account
) {
    public record AccountSummary(
            String username,
            String email,
            Integer vipDays,
            String createdAt
    ) {
    }
}
