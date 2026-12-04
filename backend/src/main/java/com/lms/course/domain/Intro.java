package com.lms.course.domain;

import java.util.UUID;

public record Intro(String summary, String description, UUID coverAssetId) {

    static final int MAX_SUMMARY = 300;
    static final int MAX_DESCRIPTION = 5000;
}
