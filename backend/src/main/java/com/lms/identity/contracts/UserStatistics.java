package com.lms.identity.contracts;

import java.util.Map;

public interface UserStatistics {

    record Counts(Map<String, Long> byRole, long locked) {}

    Counts count();
}
