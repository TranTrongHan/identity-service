package com.luketran.identity.dto.response;

import java.time.Instant;
import java.util.UUID;

// The lookup endpoint has always returned null for the two nested objects.
public record AppAccessDataResponse(UUID id, UUID accountId, UUID appId, UUID roleId, String scope,
                                    Instant createdAt, Instant deletedAt, Void app, Void role) {
}
