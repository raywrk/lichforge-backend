package lichforge.domain.dto;

public record ApiResponse(
        String status,
        String message
) {}