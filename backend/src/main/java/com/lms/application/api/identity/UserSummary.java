package com.lms.application.api.identity;

import java.util.UUID;

public record UserSummary(UUID id, String email, String displayName) {
}
