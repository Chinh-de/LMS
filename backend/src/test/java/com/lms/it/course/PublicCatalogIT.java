package com.lms.it.course;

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
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.empty;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Những gì khách chưa đăng nhập xem được. */
@SpringBootTest
@Import(TestcontainersConfiguration.class)
class PublicCatalogIT {

    @Autowired WebApplicationContext context;

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3, 4};

    @Test
    void guestsSearchPublishedCoursesAndReadTheIntroWithoutLessonContent() throws Exception {
        var api = new ApiTestClient(context);
        var teacher = api.newInstructor();
        var course = CourseFixture.published(api, teacher, 2);
        var base = "/api/v1/courses/" + course.courseId();
        var marker = "Zeta" + UUID.randomUUID().toString().substring(0, 8);

        api.put(base + "/intro", api.newInstructor().token(), "{\"summary\":\"x\",\"description\":\"y\"}")
                .andExpect(status().isForbidden());
        api.put(base + "/intro", teacher.token(),
                        "{\"summary\":\"Học " + marker + " từ đầu\",\"description\":\"## Mục tiêu\"}")
                .andExpect(status().isNoContent());

        // Tìm theo tên hoặc mô tả ngắn, không phân biệt hoa thường; ký tự % không phải ký tự đại diện
        api.get("/api/v1/courses?q=" + marker.toLowerCase(), null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].id").value(contains(course.courseId())))
                .andExpect(jsonPath("$.items[0].summary").value("Học " + marker + " từ đầu"));
        api.get("/api/v1/courses?q=%25" + marker, null).andExpect(jsonPath("$.items").value(empty()));
        api.get("/api/v1/categories", null).andExpect(status().isOk());

        api.get(base + "/preview", null)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("## Mục tiêu"))
                .andExpect(jsonPath("$.instructors[0]").value("Người dùng thử"))
                .andExpect(jsonPath("$.sections[0].lessons[*].title").value(contains("Bài 1", "Bài 2")))
                .andExpect(jsonPath("$.requiresCode").value(false))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("markdown"))))
                .andExpect(content().string(org.hamcrest.Matchers.not(
                        org.hamcrest.Matchers.containsString("@lms.test"))));

        api.post(base + "/unpublish", teacher.token(), null).andExpect(status().isNoContent());
        api.get(base + "/preview", null).andExpect(status().isNotFound());
        api.get("/api/v1/courses?q=" + marker, null).andExpect(jsonPath("$.items").value(empty()));
        // Các API khác vẫn cần đăng nhập
        api.get(base, null).andExpect(status().isUnauthorized());
        api.post("/api/v1/courses", null, "{\"title\":\"x\"}").andExpect(status().isUnauthorized());
    }

    @Test
    void theCoverMustBeAnImageOfThatCourse() throws Exception {
        var api = new ApiTestClient(context);
        var teacher = api.newInstructor();
        var course = CourseFixture.published(api, teacher, 1);
        var other = CourseFixture.published(api, teacher, 1);
        var base = "/api/v1/courses/" + course.courseId();

        var image = upload(api, teacher, course.courseId(), "bia.png", "image/png", PNG);
        var document = upload(api, teacher, course.courseId(), "a.pdf", "application/pdf",
                "%PDF-1.7 x".getBytes(StandardCharsets.US_ASCII));
        var foreign = upload(api, teacher, other.courseId(), "khac.png", "image/png", PNG);

        for (var wrong : new String[] {document, foreign, UUID.randomUUID().toString()}) {
            api.put(base + "/cover", teacher.token(), "{\"assetId\":\"" + wrong + "\"}")
                    .andExpect(status().isUnprocessableContent());
        }
        api.put(base + "/cover", teacher.token(), "{\"assetId\":\"" + image + "\"}")
                .andExpect(status().isNoContent());
        api.get(base + "/preview", null).andExpect(jsonPath("$.coverUrl").value(startsWith("http")));

        api.put(base + "/cover", teacher.token(), "{\"assetId\":null}").andExpect(status().isNoContent());
        api.get(base + "/preview", null).andExpect(jsonPath("$.coverUrl").isEmpty());
    }

    private static String upload(ApiTestClient api, ApiTestClient.TestUser teacher, String courseId,
                                 String name, String type, byte[] bytes) throws Exception {
        var started = api.post("/api/v1/courses/" + courseId + "/media", teacher.token(),
                "{\"fileName\":\"" + name + "\",\"contentType\":\"" + type + "\",\"size\":" + bytes.length + "}");
        String assetId = ApiTestClient.read(started, "$.assetId");
        try (var http = HttpClient.newHttpClient()) {
            var put = HttpRequest.newBuilder(URI.create(ApiTestClient.read(started, "$.uploadUrl")))
                    .header("Content-Type", type)
                    .PUT(HttpRequest.BodyPublishers.ofByteArray(bytes)).build();
            assertThat(http.send(put, HttpResponse.BodyHandlers.discarding()).statusCode()).isEqualTo(200);
        }
        api.post("/api/v1/media/" + assetId + "/complete", teacher.token(), null)
                .andExpect(jsonPath("$.status").value("READY"));
        return assetId;
    }
}
