package com.lms.application.api.identity;

import java.util.Map;

public interface UserStatistics {

    record Counts(Map<String, Long> byRole, long locked) {}

    Counts count();
}
