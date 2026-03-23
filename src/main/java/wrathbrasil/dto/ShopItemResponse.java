package wrathbrasil.dto;

public record ShopItemResponse(
        Integer id,
        String name,
        String categoryId,
        String rarity,
        Integer wbPoints,
        Boolean isNew,
        String imageUrl,
        String wowheadLink
) {}