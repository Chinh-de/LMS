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
import java.util.Arrays;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Dùng phần 5 MB, mức nhỏ nhất của S3, để test bằng file nhỏ. */
@SpringBootTest(properties = "lms.media.multipart-part-size=5242880")
@Import(TestcontainersConfiguration.class)
class MultipartUploadIT {

    private static final int PART = 5 * 1024 * 1024;

    @Autowired WebApplicationContext context;

    private static int put(String url, byte[] bytes) throws Exception {
        try (var http = HttpClient.newHttpClient()) {
            return http.send(HttpRequest.newBuilder(URI.create(url))
                            .PUT(HttpRequest.BodyPublishers.ofByteArray(bytes)).build(),
                    HttpResponse.BodyHandlers.discarding()).statusCode();
        }
    }

    @Test
    void aLargeFileIsUploadedInPartsAndOnlyAcceptedWhenComplete() throws Exception {
        var api = new ApiTestClient(context);
        var teacher = api.newInstructor();
        var course = CourseFixture.published(api, teacher, 1);
        var file = new byte[PART + 1024];
        System.arraycopy("%PDF-1.7".getBytes(), 0, file, 0, 8);

        var ticket = api.post("/api/v1/courses/" + course.courseId() + "/media", teacher.token(),
                        "{\"fileName\":\"lon.pdf\",\"contentType\":\"application/pdf\",\"size\":"
                                + file.length + "}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.uploadUrl").isEmpty());
        List<String> urls = ApiTestClient.read(ticket, "$.partUrls");
        String assetId = ApiTestClient.read(ticket, "$.assetId");
        var complete = "/api/v1/media/" + assetId + "/complete";
        assertThat(urls).hasSize(2);

        assertThat(put(urls.get(0), Arrays.copyOfRange(file, 0, PART))).isEqualTo(200);
        // Mới có một phần: chưa ghép, chưa đánh hỏng, client tải tiếp được
        api.post(complete, teacher.token(), null).andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("file_not_uploaded"));
        assertThat(put(urls.get(1), Arrays.copyOfRange(file, PART, file.length))).isEqualTo(200);

        api.post(complete, teacher.token(), null).andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("READY"));
    }
}
