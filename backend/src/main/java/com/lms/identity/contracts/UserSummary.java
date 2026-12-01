package com.lms.identity.contracts;

import java.util.UUID;

public record UserSummary(UUID id, String email, String displayName) {
}
