package com.lms.domain.course;

import com.lms.domain.course.content.LessonContent;
import com.lms.kernel.DomainException;
import com.lms.kernel.ForbiddenException;
import com.lms.kernel.NotFoundException;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Aggregate root của cây Khóa, Chương, Bài. Cây luôn có đúng hai cấp nên dùng hai danh sách,
 * không cần Composite.
 */
public class Course {

    private static final int MAX_ATTACHMENTS = 10;
    private static final int MAX_TITLE = 200;

    private final UUID id;
    private String title;
    private final List<Section> sections;
    private final List<Lesson> lessons;
    private final Map<UUID, MemberRole> members;
    private final Long version;
    private CourseStatus status;
    private UUID categoryId;
    private String subject = "";
    private String enrollmentCode;
    private String summary = "";
    private String description = "";
    private UUID coverAssetId;

    private Course(UUID id, String title, CourseStatus status, List<Section> sections,
                   List<Lesson> lessons, Map<UUID, MemberRole> members, Long version) {
        this.id = id;
        this.title = title;
        this.status = status;
        this.sections = new ArrayList<>(sections);
        this.lessons = new ArrayList<>(lessons);
        this.members = new HashMap<>(members);
        this.version = version;
    }

    public static Course create(UUID id, String title, UUID creatorId) {
        return new Course(id, title, CourseStatus.DRAFT, List.of(), List.of(),
                Map.of(creatorId, MemberRole.INSTRUCTOR), null);
    }

    public static Course restore(UUID id, String title, CourseStatus status, List<Section> sections,
                                 List<Lesson> lessons, Map<UUID, MemberRole> members,
                                 UUID categoryId, String enrollmentCode, Intro intro, Long version) {
        var course = new Course(id, title, status, sections, lessons, members, version);
        course.categoryId = categoryId;
        course.enrollmentCode = enrollmentCode;
        course.summary = intro.summary();
        course.description = intro.description();
        course.coverAssetId = intro.coverAssetId();
        return course;
    }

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

    public void rename(String newTitle) {
        var name = newTitle.strip();
        if (name.isEmpty() || name.length() > MAX_TITLE) {
            throw new DomainException("invalid_title", "Tên khóa dài từ 1 đến " + MAX_TITLE + " ký tự");
        }
        title = name;
    }

    /** Phần giới thiệu khách xem được trước khi đăng ký. */
    public void describe(String newSummary, String newDescription) {
        if (newSummary.length() > Intro.MAX_SUMMARY || newDescription.length() > Intro.MAX_DESCRIPTION) {
            throw new DomainException("intro_too_long", "Mô tả ngắn tối đa " + Intro.MAX_SUMMARY
                    + " ký tự, mô tả đầy đủ tối đa " + Intro.MAX_DESCRIPTION);
        }
        summary = newSummary;
        description = newDescription;
    }

    /** {@code assetId} bằng null để bỏ ảnh bìa. */
    public void useCover(UUID assetId) {
        coverAssetId = assetId;
    }

    public Intro intro() {
        return new Intro(summary, description, coverAssetId);
    }

    public void categorize(UUID newCategoryId) {
        categoryId = newCategoryId;
    }

    public void requireEnrollmentCode(String code) {
        enrollmentCode = code;
    }

    public void openEnrollment() {
        enrollmentCode = null;
    }

    public boolean admits(String code) {
        return enrollmentCode == null || (code != null && enrollmentCode.equalsIgnoreCase(code.strip()));
    }

    public Optional<String> enrollmentCode() {
        return Optional.ofNullable(enrollmentCode);
    }

    /** Môn học, để lọc danh mục; rỗng là chưa xếp môn. */
    public void assignSubject(String newSubject) {
        var name = newSubject.strip();
        if (name.length() > 50) {
            throw new DomainException("subject_too_long", "Tên môn tối đa 50 ký tự");
        }
        subject = name;
    }

    public String subject() {
        return subject;
    }

    public UUID categoryId() {
        return categoryId;
    }

    public void requireInstructor(UUID userId) {
        if (members.get(userId) != MemberRole.INSTRUCTOR) {
            throw new ForbiddenException("not_instructor", "Chỉ giảng viên của khóa được thực hiện");
        }
    }

    public void requireStaff(UUID userId) {
        if (!members.containsKey(userId)) {
            throw new ForbiddenException("not_course_staff", "Chỉ giảng viên và trợ giảng của khóa được xem");
        }
    }

    /** Thêm thành viên hoặc đổi vai trò của thành viên đã có. */
    public void assignMember(UUID userId, MemberRole role) {
        if (role != MemberRole.INSTRUCTOR) {
            requireAnotherInstructor(userId);
        }
        members.put(userId, role);
    }

    public void removeMember(UUID userId) {
        if (!members.containsKey(userId)) {
            throw new NotFoundException("member_not_found", "Người này không phải thành viên của khóa");
        }
        requireAnotherInstructor(userId);
        members.remove(userId);
    }

    private void requireAnotherInstructor(UUID leaving) {
        boolean isInstructor = members.get(leaving) == MemberRole.INSTRUCTOR;
        long instructors = members.values().stream().filter(r -> r == MemberRole.INSTRUCTOR).count();
        if (isInstructor && instructors == 1) {
            throw new DomainException("last_instructor", "Khóa học phải còn ít nhất một giảng viên");
        }
    }

    public void addSection(UUID sectionId, String sectionTitle) {
        // Đếm cả mục đã xóa để vị trí không bao giờ bị dùng lại
        sections.add(new Section(sectionId, sectionTitle, sections.size() + 1, false));
    }

    public void renameSection(UUID sectionId, String newTitle) {
        replace(activeSection(sectionId), section(sectionId).renamed(newTitle));
    }

    public void removeSection(UUID sectionId) {
        var section = activeSection(sectionId);
        requireLessonsLeft(activeLessons().stream().filter(l -> !l.sectionId().equals(sectionId)).count());
        lessons.replaceAll(l -> l.sectionId().equals(sectionId) ? l.remove() : l);
        replace(section, section.remove());
    }

    public void addLesson(UUID lessonId, UUID sectionId, String lessonTitle, LessonContent content) {
        activeSection(sectionId);
        int position = (int) lessons.stream().filter(l -> l.sectionId().equals(sectionId)).count() + 1;
        lessons.add(new Lesson(lessonId, sectionId, lessonTitle, position, content, null, List.of(), false));
    }

    public void reorderSections(List<UUID> orderedIds) {
        requireSameItems(orderedIds, activeSections().stream().map(Section::id).toList());
        sections.replaceAll(s -> s.deleted() ? s : s.movedTo(orderedIds.indexOf(s.id()) + 1));
    }

    public void reorderLessons(UUID sectionId, List<UUID> orderedIds) {
        activeSection(sectionId);
        requireSameItems(orderedIds, activeLessons().stream()
                .filter(l -> l.sectionId().equals(sectionId)).map(Lesson::id).toList());
        lessons.replaceAll(l -> orderedIds.contains(l.id()) ? l.movedTo(orderedIds.indexOf(l.id()) + 1) : l);
    }

    public void configureLesson(UUID lessonId, Instant availableFrom, List<Attachment> attachments) {
        if (attachments.size() > MAX_ATTACHMENTS) {
            throw new DomainException("too_many_attachments",
                    "Mỗi bài tối đa " + MAX_ATTACHMENTS + " tài liệu đính kèm");
        }
        var lesson = activeLesson(lessonId);
        lessons.set(lessons.indexOf(lesson), lesson.configured(availableFrom, attachments));
    }

    private static void requireSameItems(List<UUID> requested, List<UUID> current) {
        if (requested.size() != current.size() || !new HashSet<>(requested).equals(new HashSet<>(current))) {
            throw new DomainException("invalid_order", "Danh sách sắp xếp phải gồm đúng các mục hiện có");
        }
    }

    public void updateLesson(UUID lessonId, String newTitle, LessonContent content) {
        var lesson = activeLesson(lessonId);
        if (!lesson.content().type().equals(content.type())) {
            throw new DomainException("lesson_type_immutable", "Không thể đổi loại bài học");
        }
        lessons.set(lessons.indexOf(lesson), lesson.edited(newTitle, content));
    }

    public void removeLesson(UUID lessonId) {
        var lesson = activeLesson(lessonId);
        requireLessonsLeft(activeLessons().size() - 1L);
        lessons.set(lessons.indexOf(lesson), lesson.remove());
    }

    public String lessonType(UUID lessonId) {
        return activeLesson(lessonId).content().type();
    }

    public void publish() {
        if (activeLessons().isEmpty()) {
            throw empty();
        }
        status = CourseStatus.PUBLISHED;
    }

    /** Ẩn khóa khỏi người học; nội dung được giữ nguyên. */
    public void unpublish() {
        status = CourseStatus.DRAFT;
    }

    public List<Section> activeSections() {
        return sections.stream().filter(s -> !s.deleted())
                .sorted(Comparator.comparingInt(Section::position)).toList();
    }

    /** Bài còn hiệu lực, theo thứ tự chương rồi thứ tự trong chương. */
    public List<Lesson> activeLessons() {
        return activeSections().stream()
                .flatMap(section -> lessons.stream()
                        .filter(l -> !l.deleted() && l.sectionId().equals(section.id()))
                        .sorted(Comparator.comparingInt(Lesson::position)))
                .toList();
    }

    private void requireLessonsLeft(long remaining) {
        if (isPublished() && remaining == 0) {
            throw empty();
        }
    }

    private static DomainException empty() {
        return new DomainException("course_empty", "Khóa học chưa có bài học");
    }

    private Section section(UUID sectionId) {
        return sections.stream().filter(s -> s.id().equals(sectionId)).findFirst()
                .orElseThrow(() -> new NotFoundException("section_not_found", "Không tìm thấy chương"));
    }

    private Section activeSection(UUID sectionId) {
        var section = section(sectionId);
        if (section.deleted()) {
            throw new NotFoundException("section_not_found", "Không tìm thấy chương");
        }
        return section;
    }

    private Lesson activeLesson(UUID lessonId) {
        return lessons.stream().filter(l -> l.id().equals(lessonId) && !l.deleted()).findFirst()
                .orElseThrow(() -> new NotFoundException("lesson_not_found", "Không tìm thấy bài học"));
    }

    private void replace(Section old, Section updated) {
        sections.set(sections.indexOf(old), updated);
    }

    public boolean isPublished() {
        return status == CourseStatus.PUBLISHED;
    }

    public Optional<MemberRole> roleOf(UUID userId) {
        return Optional.ofNullable(members.get(userId));
    }

    public UUID id() {
        return id;
    }

    public String title() {
        return title;
    }

    public CourseStatus status() {
        return status;
    }

    /** Gồm cả mục đã xóa mềm, dùng để lưu trữ. */
    public List<Section> allSections() {
        return List.copyOf(sections);
    }

    /** Gồm cả bài đã xóa mềm, dùng để lưu trữ. */
    public List<Lesson> allLessons() {
        return List.copyOf(lessons);
    }

    public Map<UUID, MemberRole> members() {
        return Map.copyOf(members);
    }

    public Long version() {
        return version;
    }
}
