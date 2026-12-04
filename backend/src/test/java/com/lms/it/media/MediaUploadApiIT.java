package com.lms.it.media;

import com.lms.TestcontainersConfiguration;
import com.lms.support.ApiTestClient;
import com.lms.support.CourseFixture;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.web.context.WebApplicationContext;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Upload thật vào MinIO bằng link có hạn, như trình duyệt sẽ làm. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class MediaUploadApiIT {

    @Autowired WebApplicationContext context;

    private static final byte[] PDF = "%PDF-1.7 tai lieu".getBytes(StandardCharsets.US_ASCII);

    private static String request(int size) {
        return "{\"fileName\":\"Bài giảng.pdf\",\"contentType\":\"application/pdf\",\"size\":" + size + "}";
    }

    private static int put(String url, byte[] body) throws Exception {
        try (var http = HttpClient.newHttpClient()) {
            var put = HttpRequest.newBuilder(URI.create(url))
                    .header("Content-Type", "application/pdf")
                    .PUT(HttpRequest.BodyPublishers.ofByteArray(body))
                    .build();
            return http.send(put, HttpResponse.BodyHandlers.discarding()).statusCode();
        }
    }

    @Test
    void instructorUploadsADocumentThroughASignedUrl() throws Exception {
        var api = new ApiTestClient(context);
        var teacher = api.newInstructor();
        var course = CourseFixture.published(api, teacher, 1);
        var path = "/api/v1/courses/" + course.courseId() + "/media";
        var stranger = api.newStudent();

        api.post(path, stranger.token(), request(PDF.length)).andExpect(status().isForbidden());
        var started = api.post(path, teacher.token(), request(PDF.length)).andExpect(status().isCreated());
        String assetId = ApiTestClient.read(started, "$.assetId");
        String url = ApiTestClient.read(started, "$.uploadUrl");

        // Chữ ký gắn với đúng kích thước đã khai báo
        assertThat(put(url, "%PDF-1.7 mot file dai hon rat nhieu".getBytes())).isEqualTo(403);
        assertThat(put(url, PDF)).isEqualTo(200);

        api.post("/api/v1/media/" + assetId + "/complete", stranger.token(), null)
                .andExpect(status().isForbidden());
        api.post("/api/v1/media/" + assetId + "/complete", teacher.token(), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("READY"));
        api.get("/api/v1/media/" + assetId, teacher.token())
                .andExpect(jsonPath("$.fileName").value("Bài giảng.pdf"))
                .andExpect(jsonPath("$.status").value("READY"));
        api.get("/api/v1/media/" + assetId, stranger.token()).andExpect(status().isForbidden());
    }

    @Test
    void renamedExecutableIsRejected() throws Exception {
        var api = new ApiTestClient(context);
        var teacher = api.newInstructor();
        var course = CourseFixture.published(api, teacher, 1);
        var bytes = "MZ this is not a pdf".getBytes(StandardCharsets.US_ASCII);
        var started = api.post("/api/v1/courses/" + course.courseId() + "/media", teacher.token(),
                request(bytes.length));

        assertThat(put(ApiTestClient.read(started, "$.uploadUrl"), bytes)).isEqualTo(200);

        api.post("/api/v1/media/" + ApiTestClient.read(started, "$.assetId") + "/complete",
                        teacher.token(), null)
                .andExpect(jsonPath("$.status").value("FAILED"));
    }
}
