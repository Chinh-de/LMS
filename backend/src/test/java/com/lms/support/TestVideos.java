package com.lms.support;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

/** Tạo video thử bằng FFmpeg (cần có trên máy chạy test). */
public final class TestVideos {

    private TestVideos() {
    }

    public static Path mp4(Path directory, String size, int seconds) throws IOException, InterruptedException {
        var file = directory.resolve("input.mp4");
        var process = new ProcessBuilder("ffmpeg", "-y", "-loglevel", "error",
                "-f", "lavfi", "-i", "testsrc2=size=" + size + ":rate=25",
                "-f", "lavfi", "-i", "sine=frequency=440", "-t", String.valueOf(seconds),
                "-c:v", "libx264", "-preset", "ultrafast", "-pix_fmt", "yuv420p", "-c:a", "aac",
                file.toString())
                .redirectErrorStream(true)
                .redirectOutput(directory.resolve("generate.log").toFile())
                .start();
        if (!process.waitFor(60, TimeUnit.SECONDS) || process.exitValue() != 0) {
            throw new IllegalStateException(Files.readString(directory.resolve("generate.log")));
        }
        return file;
    }
}
