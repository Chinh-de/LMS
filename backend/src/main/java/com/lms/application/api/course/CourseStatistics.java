package com.lms.application.api.course;

public interface CourseStatistics {

    record Counts(long published, long draft) {}

    Counts count();
}
