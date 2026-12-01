package com.lms.course.contracts;

public interface CourseStatistics {

    record Counts(long published, long draft) {}

    Counts count();
}
