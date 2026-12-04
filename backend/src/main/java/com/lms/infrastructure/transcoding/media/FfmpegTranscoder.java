package com.lms.infrastructure.transcoding.media;

import com.lms.application.port.media.TranscodingFailedException;
import com.lms.application.port.media.VideoTranscoder;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.TimeUnit;

/** Chạy FFmpeg như tiến trình con: HLS VOD hai chất lượng 720p và 360p, không phóng to. */
class FfmpegTranscoder implements VideoTranscoder {

    private static final int ERROR_TAIL = 2000;

    private final String executable;
    private final Duration timeout;

    FfmpegTranscoder(String executable, Duration timeout) {
        this.executable = executable;
        this.timeout = timeout;
    }

    private record Rendition(String name, int height, String maxRate, String bufferSize, int bandwidth) {}

    private static final List<Rendition> RENDITIONS = List.of(
            new Rendition("v720", 720, "2800k", "5600k", 3_000_000),
            new Rendition("v360", 360, "800k", "1600k", 900_000));

    @Override
    public void transcode(Path input, Path outputDirectory) {
        var master = new StringBuilder("#EXTM3U\n#EXT-X-VERSION:3\n");
        // shortcut: hai lượt FFmpeg tuần tự, video nguồn nhỏ hơn 360p cho hai bản giống nhau
        for (var rendition : RENDITIONS) {
            run(command(input, outputDirectory, rendition), outputDirectory.resolveSibling("ffmpeg.log"));
            master.append("#EXT-X-STREAM-INF:BANDWIDTH=").append(rendition.bandwidth()).append('\n')
                    .append(rendition.name()).append(".m3u8\n");
        }
        try {
            Files.writeString(outputDirectory.resolve("index.m3u8"), master);
        } catch (IOException e) {
            throw new TranscodingFailedException("Không ghi được playlist tổng", e);
        }
    }

    private List<String> command(Path input, Path outputDirectory, Rendition rendition) {
        return List.of(executable, "-nostdin", "-y", "-loglevel", "error",
                // Ép đọc như MP4 và chỉ cho giao thức file: file giả playlist không kéo được file khác
                "-protocol_whitelist", "file", "-f", "mov", "-i", input.toAbsolutePath().toString(),
                "-map", "0:v:0", "-map", "0:a:0?",
                "-c:v", "libx264", "-preset", "veryfast", "-pix_fmt", "yuv420p",
                "-maxrate", rendition.maxRate(), "-bufsize", rendition.bufferSize(),
                "-vf", "scale=-2:'trunc(min(" + rendition.height() + ",ih)/2)*2'",
                // Keyframe theo thời gian nên segment đều 6 giây với mọi tốc độ khung hình
                "-force_key_frames", "expr:gte(t,n_forced*6)",
                "-c:a", "aac",
                "-hls_time", "6", "-hls_playlist_type", "vod",
                "-hls_segment_filename",
                outputDirectory.resolve(rendition.name() + "_%05d.ts").toString(),
                outputDirectory.resolve(rendition.name() + ".m3u8").toString());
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
