# Prototype (dạng đơn giản): nhân bản khóa học

## Vấn đề
Mở lại khóa cho học kỳ mới cần chép cả cây chương, bài và phần giới thiệu, nhưng đổi ID và không chép thành viên,
mã lớp, mục đã xóa.

## Vai trò
| Vai trò GoF | Trong dự án |
| --- | --- |
| Prototype | `Course`, tự sao chép |
| Client | use case nhân bản khóa |

## Mã
`backend/src/main/java/com/lms/domain/course/Course.java`

```java
/**
 * Nhân bản cho học kỳ mới: bản nháp, ID mới cho mọi chương và bài, dùng lại file đã tải lên.
 * Không chép thành viên, mã lớp và mục đã xóa.
 */
public Course copy(UUID newCourseId, UUID ownerId) {
    var result = create(newCourseId, title + " (bản sao)", ownerId);
    result.categoryId = categoryId;
    result.subject = subject;
    result.summary = summary;
    result.description = description;
    result.coverAssetId = coverAssetId;
    var sectionIds = new HashMap<UUID, UUID>();
    for (var section : activeSections()) {
        var newId = UUID.randomUUID();
        sectionIds.put(section.id(), newId);
        result.sections.add(new Section(newId, section.title(), section.position(), false));
    }
    for (var l : activeLessons()) {
        result.lessons.add(new Lesson(UUID.randomUUID(), sectionIds.get(l.sectionId()), l.title(),
                l.position(), l.content(), l.availableFrom(), l.attachments(), false));
    }
    return result;
}
```

## Ghi chú
Chỉ aggregate biết trường nào được chép. Đây là dạng đơn giản: không có interface `Prototype` hay cây lớp con,
vì chỉ có một loại đối tượng.

**Bằng chứng:** `CourseCopyTest`.
