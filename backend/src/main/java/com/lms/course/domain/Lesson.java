package com.lms.course.domain;

import java.util.UUID;

public record Lesson(UUID id, String title, int position) {
}
