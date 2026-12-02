package com.lms.engagement.presentation.event;

import com.lms.assessment.contracts.AssignmentDueSoon;
import com.lms.assessment.contracts.AssignmentGraded;
import com.lms.assessment.contracts.AssignmentPublished;
import com.lms.assessment.contracts.QuizGraded;
import com.lms.course.contracts.LessonAdded;
import com.lms.engagement.application.usecase.NotifyUseCase;
import com.lms.learning.contracts.CourseCompleted;
import com.lms.learning.contracts.CourseParticipants;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

/** Đổi sự kiện nghiệp vụ thành nội dung thông báo và người nhận. */
@Component
class NotificationEventsListener {

    private static final DateTimeFormatter TIME =
            DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy").withZone(ZoneId.of("Asia/Ho_Chi_Minh"));

    private final NotifyUseCase notify;
    private final CourseParticipants participants;

    NotificationEventsListener(NotifyUseCase notify, CourseParticipants participants) {
        this.notify = notify;
        this.participants = participants;
    }

    @ApplicationModuleListener(id = "engagement.notify-lesson-added")
    void on(LessonAdded event) {
        notify.execute(new NotifyUseCase.Command(event.eventId(), participants.studentIds(event.courseId()),
                event.courseId(), "Bài học mới: " + event.title(),
                "Khóa học của bạn vừa có bài mới: " + event.title() + "."));
    }

    @ApplicationModuleListener(id = "engagement.notify-assignment-published")
    void on(AssignmentPublished event) {
        notify.execute(new NotifyUseCase.Command(event.eventId(), participants.studentIds(event.courseId()),
                event.courseId(), "Bài tập mới: " + event.title(),
                "Hạn nộp " + time(event.dueAt()) + " (giờ Việt Nam)."));
    }

    @ApplicationModuleListener(id = "engagement.notify-assignment-due-soon")
    void on(AssignmentDueSoon event) {
        var waiting = participants.studentIds(event.courseId()).stream()
                .filter(id -> !event.settledStudentIds().contains(id))
                .toList();
        notify.execute(new NotifyUseCase.Command(event.eventId(), waiting, event.courseId(),
                "Sắp đến hạn: " + event.title(),
                "Bạn chưa nộp. Hạn nộp " + time(event.dueAt()) + " (giờ Việt Nam)."));
    }

    @ApplicationModuleListener(id = "engagement.notify-assignment-graded")
    void on(AssignmentGraded event) {
        notify.execute(new NotifyUseCase.Command(event.eventId(), List.of(event.studentId()),
                event.courseId(), "Đã có điểm: " + event.title(),
                "Điểm của bạn: " + event.score() + "/" + event.maxScore() + "."));
    }

    @ApplicationModuleListener(id = "engagement.notify-quiz-graded")
    void on(QuizGraded event) {
        notify.execute(new NotifyUseCase.Command(event.eventId(), List.of(event.studentId()),
                event.courseId(), "Đã chấm bài kiểm tra",
                "Lượt vừa nộp đạt " + event.scorePercent() + "%. Điểm bài kiểm tra: "
                        + event.gradePercent() + "%."));
    }

    @ApplicationModuleListener(id = "engagement.notify-course-completed")
    void on(CourseCompleted event) {
        notify.execute(new NotifyUseCase.Command(event.eventId(), List.of(event.studentId()),
                event.courseId(), "Bạn đã hoàn thành khóa học", "Chứng chỉ đã sẵn sàng để tải."));
    }

    private static String time(Instant instant) {
        return TIME.format(instant);
    }
}
