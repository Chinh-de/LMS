package com.lms.support;

import java.util.ArrayList;
import java.util.List;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Tạo khóa đã xuất bản qua API thật. */
public record CourseFixture(String courseId, List<String> lessonIds) {

    public static CourseFixture published(ApiTestClient api, ApiTestClient.TestUser teacher, int lessons)
            throws Exception {
        var created = api.post("/api/v1/courses", teacher.token(), "{\"title\":\"Khóa thử\"}")
                .andExpect(status().isCreated());
        String courseId = ApiTestClient.read(created, "$.id");
        var base = "/api/v1/courses/" + courseId;
        var section = api.post(base + "/sections", teacher.token(), "{\"title\":\"Chương 1\"}")
                .andExpect(status().isCreated());
        String sectionId = ApiTestClient.read(section, "$.id");
        var ids = new ArrayList<String>();
        for (int i = 1; i <= lessons; i++) {
            var lesson = api.post(base + "/sections/" + sectionId + "/lessons", teacher.token(),
                            "{\"title\":\"Bài " + i + "\",\"type\":\"ARTICLE\",\"data\":{\"markdown\":\"x\"}}")
                    .andExpect(status().isCreated());
            ids.add(ApiTestClient.read(lesson, "$.id"));
        }
        api.post(base + "/publish", teacher.token(), null).andExpect(status().isNoContent());
        return new CourseFixture(courseId, ids);
    }
}
