package com.lms.media;

import com.lms.TestcontainersConfiguration;
import com.lms.media.application.port.MediaStorage;
import com.lms.media.application.port.ProcessingQueue;
import com.lms.media.application.usecase.ProcessVideoUseCase;
import com.lms.support.ApiTestClient;
import com.lms.support.CourseFixture;
import com.lms.support.TestVideos;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.context.WebApplicationContext;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Luồng thật: upload MP4 vào MinIO, FFmpeg chuyển sang HLS, đưa kết quả lên MinIO. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class VideoProcessingIT {

    @Autowired WebApplicationContext context;
    @Autowired ProcessVideoUseCase processVideo;
    @Autowired ProcessingQueue queue;
    @Autowired MediaStorage storage;
    @Autowired JdbcTemplate jdbc;
    @TempDir Path dir;

    @BeforeEach
    void emptyQueue() {
        jdbc.update("update media.assets set status = 'FAILED' where status = 'PROCESSING'");
    }

    private record Uploaded(ApiTestClient api, ApiTestClient.TestUser teacher, String assetId) {}

    private Uploaded upload(byte[] bytes) throws Exception {
        var api = new ApiTestClient(context);
        var teacher = api.newUser(false);
        var course = CourseFixture.published(api, teacher, 1);
        var started = api.post("/api/v1/courses/" + course.courseId() + "/media", teacher.token(),
                "{\"fileName\":\"v.mp4\",\"contentType\":\"video/mp4\",\"size\":" + bytes.length + "}");
        try (var http = HttpClient.newHttpClient()) {
            var put = HttpRequest.newBuilder(URI.create(ApiTestClient.read(started, "$.uploadUrl")))
                    .header("Content-Type", "video/mp4")
                    .PUT(HttpRequest.BodyPublishers.ofByteArray(bytes)).build();
            assertThat(http.send(put, HttpResponse.BodyHandlers.discarding()).statusCode()).isEqualTo(200);
        }
        String assetId = ApiTestClient.read(started, "$.assetId");
        api.post("/api/v1/media/" + assetId + "/complete", teacher.token(), null)
                .andExpect(jsonPath("$.status").value("PROCESSING"));
        return new Uploaded(api, teacher, assetId);
    }

    @Test
    void uploadedVideoBecomesPlayableHls() throws Exception {
        var video = upload(Files.readAllBytes(TestVideos.mp4(dir, "640x360", 3)));

        assertThat(processVideo.processNext()).isTrue();

        video.api().get("/api/v1/media/" + video.assetId(), video.teacher().token())
                .andExpect(jsonPath("$.status").value("READY"));
        assertThat(storage.size("hls/" + video.assetId() + "/v1/index.m3u8")).isPresent();
        assertThat(storage.size("hls/" + video.assetId() + "/v1/v360_00000.ts")).isPresent();
        assertThat(processVideo.processNext()).isFalse();
    }

    private static HttpResponse<String> fetch(String url) throws Exception {
        try (var http = HttpClient.newHttpClient()) {
            return http.send(HttpRequest.newBuilder(URI.create(url)).build(),
                    HttpResponse.BodyHandlers.ofString());
        }
    }

    private static void completeFirstLesson(ApiTestClient api, ApiTestClient.TestUser student,
                                            String courseBase, String enrollmentId) throws Exception {
        String lessonId = ApiTestClient.read(
                api.get(courseBase + "/learning", student.token()), "$.lessons[0].lessonId");
        api.post("/api/v1/enrollments/" + enrollmentId + "/lessons/" + lessonId + "/completion",
                student.token(), null).andExpect(status().isOk());
    }

    @Test
    void onlyStaffAndEnrolledStudentsCanPlayThroughExpiringLinks() throws Exception {
        var video = upload(Files.readAllBytes(TestVideos.mp4(dir, "320x240", 2)));
        processVideo.processNext();
        var api = video.api();
        var teacher = video.teacher();
        String courseId = ApiTestClient.read(
                api.get("/api/v1/media/" + video.assetId(), teacher.token()), "$.courseId");
        var base = "/api/v1/courses/" + courseId;
        String sectionId = ApiTestClient.read(api.get(base, teacher.token()), "$.sections[0].id");
        api.post(base + "/sections/" + sectionId + "/lessons", teacher.token(),
                        "{\"title\":\"Video\",\"type\":\"VIDEO\",\"data\":{\"source\":\"UPLOAD\","
                                + "\"assetId\":\"" + video.assetId() + "\"}}")
                .andExpect(status().isCreated());
        var student = api.newUser(false);
        var playbackPath = "/api/v1/media/" + video.assetId() + "/playback";

        api.post(playbackPath, student.token(), null).andExpect(status().isForbidden());
        var enrolled = api.post(base + "/enrollments", student.token(), null).andExpect(status().isCreated());
        // Video là bài thứ hai: đăng ký rồi vẫn bị chặn cho đến khi học xong bài trước
        api.post(playbackPath, student.token(), null).andExpect(status().isForbidden());
        completeFirstLesson(api, student, base, ApiTestClient.read(enrolled, "$.id"));
        var issued = api.post(playbackPath, student.token(), null).andExpect(status().isOk());
        String playlistUrl = ApiTestClient.read(issued, "$.playlistUrl");

        // Playlist không cần header đăng nhập vì token nằm trong đường dẫn
        var playlist = api.get(playlistUrl, null).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        assertThat(playlist).contains("v720.m3u8", "v360.m3u8");
        var variant = api.get(playlistUrl.replace("index.m3u8", "v360.m3u8"), null).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();
        var segment = variant.lines().filter(line -> line.startsWith("http")).findFirst().orElseThrow();
        assertThat(fetch(segment).statusCode()).isEqualTo(200);
        assertThat(fetch(segment.substring(0, segment.indexOf('?'))).statusCode())
                .as("bucket riêng tư: không có chữ ký thì bị từ chối").isEqualTo(403);
        api.get(playlistUrl.replace("/index.m3u8", "x/index.m3u8"), null).andExpect(status().isForbidden());

        // Khóa bản sao dùng lại file: học viên của bản sao cũng phải xem được
        var copied = api.post(base + "/copy", teacher.token(), null);
        String copyBase = "/api/v1/courses/" + ApiTestClient.<String>read(copied, "$.id");
        var other = api.newUser(false);
        api.post(playbackPath, other.token(), null).andExpect(status().isForbidden());
        api.post(copyBase + "/publish", teacher.token(), null).andExpect(status().isNoContent());
        var joined = api.post(copyBase + "/enrollments", other.token(), null).andExpect(status().isCreated());
        completeFirstLesson(api, other, copyBase, ApiTestClient.read(joined, "$.id"));
        api.post(playbackPath, other.token(), null).andExpect(status().isOk());
    }

    @Test
    void brokenVideoFailsAfterThreeAttemptsAndCanBeRetried() throws Exception {
        var video = upload(new byte[]{0, 0, 0, 24, 'f', 't', 'y', 'p', 'm', 'p', '4', '2', 1, 2, 3});
        var path = "/api/v1/media/" + video.assetId();

        for (int attempt = 0; attempt < 3; attempt++) {
            jdbc.update("update media.assets set claimed_until = null where id = ?",
                    UUID.fromString(video.assetId()));
            assertThat(processVideo.processNext()).isTrue();
        }
        video.api().get(path, video.teacher().token()).andExpect(jsonPath("$.status").value("FAILED"));

        video.api().post(path + "/retry", video.teacher().token(), null).andExpect(status().isNoContent());
        video.api().get(path, video.teacher().token()).andExpect(jsonPath("$.status").value("PROCESSING"));
        assertThat(processVideo.processNext()).isTrue();
        video.api().post(path + "/retry", video.teacher().token(), null)
                .andExpect(status().isUnprocessableContent());
    }

    @Test
    void aClaimedVideoIsNotHandedToASecondWorker() throws Exception {
        upload(Files.readAllBytes(TestVideos.mp4(dir, "320x240", 1)));

        assertThat(queue.claimNext(Duration.ofMinutes(5), 3)).isPresent();
        assertThat(queue.claimNext(Duration.ofMinutes(5), 3)).isEmpty();
    }
}
