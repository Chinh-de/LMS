package com.lms.application.port.media;

import java.nio.file.Path;

public interface VideoTranscoder {

    /** Ghi {@code index.m3u8} và các segment vào {@code outputDirectory}. */
    void transcode(Path input, Path outputDirectory);
}
