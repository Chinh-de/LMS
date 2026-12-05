-- Lượt làm cấp thêm cho từng học viên, cộng vào số lượt chung của bài kiểm tra
create table quiz_extra_attempts (
    quiz_id    uuid    not null references quizzes (id),
    student_id uuid    not null,
    extra      integer not null check (extra between 1 and 20),
    primary key (quiz_id, student_id)
);
