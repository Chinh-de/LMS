package com.lms.media.infrastructure.transcoding;

import com.lms.media.application.port.TranscodingFailedException;
import com.lms.media.application.port.VideoTranscoder;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;

/** Chạy FFmpeg như tiến trình con: HLS VOD, cao tối đa 720p, không phóng to. */
class FfmpegTranscoder implements VideoTranscoder {

    private static final int ERROR_TAIL = 2000;

    private final String executable;
    private final Duration timeout;

    FfmpegTranscoder(String executable, Duration timeout) {
        this.executable = executable;
        this.timeout = timeout;
    }

    @Override
    public void transcode(Path input, Path outputDirectory) {
        var command = List.of(executable, "-nostdin", "-y", "-loglevel", "error",
                // Ép đọc như MP4 và chỉ cho giao thức file: file giả playlist không kéo được file khác
                "-protocol_whitelist", "file", "-f", "mov", "-i", input.toAbsolutePath().toString(),
                "-map", "0:v:0", "-map", "0:a:0?",
                "-c:v", "libx264", "-preset", "veryfast", "-pix_fmt", "yuv420p",
                "-vf", "scale=-2:'trunc(min(720,ih)/2)*2'",
                // Keyframe theo thời gian nên segment đều 6 giây với mọi tốc độ khung hình
                "-force_key_frames", "expr:gte(t,n_forced*6)",
                "-c:a", "aac",
                "-hls_time", "6", "-hls_playlist_type", "vod",
                "-hls_segment_filename", outputDirectory.resolve("seg_%05d.ts").toString(),
                outputDirectory.resolve("index.m3u8").toString());
        run(command, outputDirectory.resolveSibling("ffmpeg.log"));
    }

    private void run(List<String> command, Path log) {
        try {
            var process = new ProcessBuilder(command)
                    .redirectErrorStream(true)
                    .redirectOutput(log.toFile())
                    .start();
            try {
                if (!process.waitFor(timeout.toMillis(), TimeUnit.MILLISECONDS)) {
                    throw new TranscodingFailedException("FFmpeg chạy quá " + timeout);
                }
            } finally {
                process.destroyForcibly();
            }
            if (process.exitValue() != 0) {
                var output = Files.readString(log);
                throw new TranscodingFailedException("FFmpeg lỗi: "
                        + output.substring(Math.max(0, output.length() - ERROR_TAIL)));
            }
        } catch (IOException e) {
            throw new TranscodingFailedException("Không chạy được FFmpeg", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new TranscodingFailedException("Bị ngắt khi chuyển mã", e);
        }
    }
}
