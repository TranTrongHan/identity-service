package com.luketran.identity.dto.response;

import java.time.LocalDateTime;
import java.util.UUID;

// The lookup endpoint has always returned null for the two nested objects.
public record AppAccessDataResponse(UUID id, UUID accountId, UUID appId, UUID roleId, String scope,
                                    LocalDateTime createdAt, LocalDateTime deletedAt, Void app, Void role) {
}
