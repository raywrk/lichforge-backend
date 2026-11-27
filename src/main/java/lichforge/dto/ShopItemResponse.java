package lichforge.dto;

/**
 * DTO público da loja. `vipDays` é a moeda real; `wbPoints` é mantido como alias
 * para clients antigos enquanto a interface é atualizada.
 */
public record ShopItemResponse(
        Integer id,
        String name,
        String categoryId,
        String rarity,
        Integer vipDays,
        Integer wbPoints,
        Boolean isNew,
        Boolean isActive,
        Boolean stackable,
        Integer stackSize,
        Integer maxQuantity,
        String imageUrl,
        String wowheadLink
) {}
