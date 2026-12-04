# Strategy: cách chấm bài kiểm tra

## Vấn đề
Giảng viên chọn cho từng bài kiểm tra: đúng hết mới được điểm, hoặc chấm theo phần cho câu nhiều đáp án.
Thuật toán đổi theo cấu hình lúc chạy.

## Vai trò
| Vai trò GoF | Trong dự án |
| --- | --- |
| Strategy | `ScoringStrategy` |
| ConcreteStrategy | `AllOrNothingScoring`, `PartialCreditScoring` |
| Context | `Attempt.submit` |
| Nơi chọn | enum `ScoringMode`, lưu cùng bài kiểm tra |

## Mã

### 1. Giao diện
`backend/src/main/java/com/lms/domain/assessment/ScoringStrategy.java`

```java
/** Cách chấm một câu, trả về phần điểm từ 0 đến 1. Xem docs/patterns/scoring-strategy.md. */
public interface ScoringStrategy {

    double score(PaperQuestion question, Answer answer);
}
```

### 2. Hai thuật toán
`backend/src/main/java/com/lms/domain/assessment/AllOrNothingScoring.java`

```java
/** Đúng hoàn toàn mới được điểm. */
class AllOrNothingScoring implements ScoringStrategy {

    @Override
    public double score(PaperQuestion question, Answer answer) {
        if (question.type() == QuestionType.SHORT_ANSWER) {
            return answer.text() != null && question.acceptedAnswers().stream()
                    .anyMatch(accepted -> normalize(accepted).equals(normalize(answer.text()))) ? 1 : 0;
        }
        var correct = IntStream.range(0, question.options().size())
                .filter(i -> question.options().get(i).correct()).boxed().toList();
        return correct.equals(answer.selected()) ? 1 : 0;
    }

    /** Bỏ qua hoa thường, khoảng trắng thừa và cách gõ dấu (dựng sẵn hay tổ hợp). */
    private static String normalize(String value) {
        return Normalizer.normalize(value, Normalizer.Form.NFC)
                .strip().replaceAll("\\s+", " ").toLowerCase();
    }
}
```

`backend/src/main/java/com/lms/domain/assessment/PartialCreditScoring.java`

```java
/**
 * Câu nhiều đáp án được chấm theo phần: (số chọn đúng − số chọn sai) / số đáp án đúng, không âm,
 * nên chọn hết không được trọn điểm. Loại câu khác chấm như {@link AllOrNothingScoring}.
 */
class PartialCreditScoring implements ScoringStrategy {

    private final ScoringStrategy exact = new AllOrNothingScoring();

    @Override
    public double score(PaperQuestion question, Answer answer) {
        if (question.type() != QuestionType.MULTIPLE_CHOICE) {
            return exact.score(question, answer);
        }
        long total = question.options().stream().filter(Option::correct).count();
        long right = answer.selected().stream().filter(i -> question.options().get(i).correct()).count();
        long wrong = answer.selected().size() - right;
        return Math.max(0, right - wrong) / (double) total;
    }
}
```

### 3. Chọn thuật toán
`backend/src/main/java/com/lms/domain/assessment/ScoringMode.java`

```java
/** Giảng viên chọn cách chấm cho từng bài kiểm tra. */
public enum ScoringMode {

    ALL_OR_NOTHING(new AllOrNothingScoring()),
    PARTIAL(new PartialCreditScoring());

    private final ScoringStrategy strategy;

    ScoringMode(ScoringStrategy strategy) {
        this.strategy = strategy;
    }

    public ScoringStrategy strategy() {
        return strategy;
    }
}
```

### 4. Context chỉ biết giao diện
`backend/src/main/java/com/lms/domain/assessment/Attempt.java`

```java
/** Idempotent. Trả về true đúng một lần, khi bài vừa được nộp và chấm. */
public boolean submit(ScoringStrategy scoring, Instant now) {
    if (submittedAt != null) {
        return false;
    }
    submittedAt = now.isAfter(deadline) ? deadline : now;
    double points = paper.stream()
            .filter(q -> answers.containsKey(q.questionId()))
            .mapToDouble(q -> scoring.score(q, answers.get(q.questionId())))
            .sum();
    // Cộng một lượng rất nhỏ để sai số số thực không làm 100% thành 99%
    scorePercent = (int) (points * 100 / paper.size() + 1e-9);
    return true;
}
```

## Lợi ích
Thêm cách chấm là thêm một class và một hằng trong `ScoringMode`; `Attempt` không đổi.

**Bằng chứng:** `AttemptTest`.
