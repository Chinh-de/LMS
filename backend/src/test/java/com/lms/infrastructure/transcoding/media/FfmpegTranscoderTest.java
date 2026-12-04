package com.lms.infrastructure.transcoding.media;

import com.lms.application.port.media.TranscodingFailedException;
import com.lms.support.TestVideos;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class FfmpegTranscoderTest {

    @TempDir Path dir;

    private final FfmpegTranscoder transcoder = new FfmpegTranscoder("ffmpeg", Duration.ofMinutes(2));

    private String probeSize(Path playlist) throws Exception {
        var process = new ProcessBuilder("ffprobe", "-v", "error", "-select_streams", "v:0",
                "-show_entries", "stream=width,height", "-of", "csv=p=0", playlist.toString()).start();
        var text = new String(process.getInputStream().readAllBytes()).strip();
        process.waitFor(30, TimeUnit.SECONDS);
        return text.lines().findFirst().orElse("");
    }

    @Test
    void producesAMasterPlaylistWith720pAnd360pRenditions() throws Exception {
        var input = TestVideos.mp4(dir, "1920x1080", 13);
        var output = Files.createDirectory(dir.resolve("out"));

        transcoder.transcode(input, output);

        assertThat(Files.readString(output.resolve("index.m3u8")))
                .contains("#EXT-X-STREAM-INF:BANDWIDTH=", "v720.m3u8", "v360.m3u8");
        for (var variant : new String[]{"v720", "v360"}) {
            var playlist = Files.readString(output.resolve(variant + ".m3u8"));
            assertThat(playlist).contains("#EXT-X-PLAYLIST-TYPE:VOD", "#EXT-X-ENDLIST");
            // 13 giây, mỗi đoạn 6 giây; hai bản cắt trùng nhau để đổi chất lượng giữa chừng được
            assertThat(playlist.lines().filter(line -> line.endsWith(".ts"))).hasSize(3)
                    .allSatisfy(segment -> assertThat(output.resolve(segment)).exists());
        }
        assertThat(probeSize(output.resolve("v720.m3u8"))).startsWith("1280,720");
        assertThat(probeSize(output.resolve("v360.m3u8"))).startsWith("640,360");
    }

    @Test
    void smallVideoIsNotUpscaled() throws Exception {
        var input = TestVideos.mp4(dir, "320x240", 2);
        var output = Files.createDirectory(dir.resolve("out"));

        transcoder.transcode(input, output);

        assertThat(probeSize(output.resolve("v720.m3u8"))).startsWith("320,240");
        assertThat(probeSize(output.resolve("v360.m3u8"))).startsWith("320,240");
    }

    @Test
    void fileThatIsNotAVideoFails() throws Exception {
        var input = Files.writeString(dir.resolve("fake.mp4"), "#EXTM3U\nfile:///etc/passwd\n");
        var output = Files.createDirectory(dir.resolve("out"));

        assertThatThrownBy(() -> transcoder.transcode(input, output))
                .isInstanceOf(TranscodingFailedException.class);
    }
}
