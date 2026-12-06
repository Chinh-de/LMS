package com.lms.it.flashcard;

import com.lms.TestcontainersConfiguration;
import com.lms.support.ApiTestClient;
import com.lms.support.CourseFixture;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.web.context.WebApplicationContext;

import java.util.UUID;

import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Import(TestcontainersConfiguration.class)
class FlashcardApiIT {

    @Autowired WebApplicationContext context;

    private record Setup(ApiTestClient api, ApiTestClient.TestUser teacher, ApiTestClient.TestUser student,
                         String courseId) {}

    private Setup setup() throws Exception {
        var api = new ApiTestClient(context);
        var teacher = api.newInstructor();
        var student = api.newStudent();
        var courseId = CourseFixture.published(api, teacher, 1).courseId();
        api.post("/api/v1/courses/" + courseId + "/enrollments", student.token(), null)
                .andExpect(status().isCreated());
        return new Setup(api, teacher, student, courseId);
    }

    @Test
    void teacherBuildsDeckAndStudentReviewsDueCards() throws Exception {
        var s = setup();
        var api = s.api();
        var created = api.post("/api/v1/courses/" + s.courseId() + "/decks", s.teacher().token(),
                        "{\"title\":\"Từ vựng\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.courseId").value(s.courseId()))
                .andExpect(jsonPath("$.title").value("Từ vựng"))
                .andExpect(jsonPath("$.cardCount").value(0));
        String deckId = ApiTestClient.read(created, "$.id");
        var card = api.post("/api/v1/decks/" + deckId + "/cards", s.teacher().token(),
                        "{\"front\":\"apple\",\"back\":\"quả táo\"}")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.front").value("apple"));
        String cardId = ApiTestClient.read(card, "$.id");
        api.post("/api/v1/decks/" + deckId + "/cards", s.teacher().token(), "{\"front\":\"pear\",\"back\":\"lê\"}")
                .andExpect(status().isCreated());
        api.put("/api/v1/decks/" + deckId, s.teacher().token(), "{\"title\":\"Từ vựng bài 1\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cardCount").value(2));

        api.get("/api/v1/courses/" + s.courseId() + "/decks", s.student().token())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].title").value("Từ vựng bài 1"))
                .andExpect(jsonPath("$[0].cardCount").value(2))
                .andExpect(jsonPath("$[0].dueCount").value(2));
        api.get("/api/v1/decks/" + deckId + "/cards", s.student().token())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].back").value("quả táo"));

        api.post("/api/v1/cards/" + cardId + "/review", s.student().token(), "{\"remembered\":true}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.box").value(2))
                .andExpect(jsonPath("$.dueAt").isNotEmpty());
        api.get("/api/v1/decks/" + deckId + "/due", s.student().token())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].front").value("pear"))
                .andExpect(jsonPath("$[0].box").value(1));
        api.post("/api/v1/cards/" + cardId + "/review", s.student().token(), "{\"remembered\":false}")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("card_not_due"));

        api.put("/api/v1/cards/" + cardId, s.teacher().token(), "{\"front\":\"apple\",\"back\":\"táo\"}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.back").value("táo"));
        api.delete("/api/v1/cards/" + cardId, s.teacher().token()).andExpect(status().isNoContent());
        api.delete("/api/v1/decks/" + deckId, s.teacher().token()).andExpect(status().isNoContent());
        api.get("/api/v1/decks/" + deckId + "/cards", s.student().token()).andExpect(status().isNotFound());
    }

    @Test
    void outsidersAndStudentsAreLimited() throws Exception {
        var s = setup();
        var api = s.api();
        var outsider = api.newStudent();
        String deckId = ApiTestClient.read(api.post("/api/v1/courses/" + s.courseId() + "/decks",
                s.teacher().token(), "{\"title\":\"Bộ thẻ\"}").andExpect(status().isCreated()), "$.id");
        String cardId = ApiTestClient.read(api.post("/api/v1/decks/" + deckId + "/cards", s.teacher().token(),
                "{\"front\":\"a\",\"back\":\"b\"}").andExpect(status().isCreated()), "$.id");

        api.get("/api/v1/courses/" + s.courseId() + "/decks", null).andExpect(status().isUnauthorized());
        api.get("/api/v1/courses/" + s.courseId() + "/decks", outsider.token()).andExpect(status().isForbidden());
        api.get("/api/v1/decks/" + deckId + "/cards", outsider.token()).andExpect(status().isForbidden());
        api.get("/api/v1/decks/" + deckId + "/due", outsider.token()).andExpect(status().isForbidden());
        api.post("/api/v1/cards/" + cardId + "/review", outsider.token(), "{\"remembered\":true}")
                .andExpect(status().isForbidden());
        api.post("/api/v1/courses/" + s.courseId() + "/decks", s.student().token(), "{\"title\":\"x\"}")
                .andExpect(status().isForbidden());
        api.post("/api/v1/decks/" + deckId + "/cards", s.student().token(), "{\"front\":\"a\",\"back\":\"b\"}")
                .andExpect(status().isForbidden());
        api.delete("/api/v1/decks/" + deckId, s.student().token()).andExpect(status().isForbidden());
    }

    @Test
    void rejectsInvalidInput() throws Exception {
        var s = setup();
        var api = s.api();
        String deckId = ApiTestClient.read(api.post("/api/v1/courses/" + s.courseId() + "/decks",
                s.teacher().token(), "{\"title\":\"Bộ thẻ\"}").andExpect(status().isCreated()), "$.id");

        api.post("/api/v1/courses/" + s.courseId() + "/decks", s.teacher().token(), "{\"title\":\"  \"}")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("invalid_deck_title"));
        api.post("/api/v1/decks/" + deckId + "/cards", s.teacher().token(),
                        "{\"front\":\"" + "a".repeat(501) + "\",\"back\":\"b\"}")
                .andExpect(status().isUnprocessableContent())
                .andExpect(jsonPath("$.code").value("invalid_card_front"));
        api.post("/api/v1/decks/" + deckId + "/cards", s.teacher().token(), "{\"front\":\"a\"}")
                .andExpect(status().isBadRequest());
        api.post("/api/v1/cards/" + UUID.randomUUID() + "/review", s.student().token(), "{}")
                .andExpect(status().isBadRequest());
        api.post("/api/v1/cards/" + UUID.randomUUID() + "/review", s.student().token(), "{\"remembered\":true}")
                .andExpect(status().isNotFound());
        api.put("/api/v1/decks/" + UUID.randomUUID(), s.teacher().token(), "{\"title\":\"x\"}")
                .andExpect(status().isNotFound());
    }
}
