package com.lms.course.application.query;

import com.lms.course.application.port.CategoryStore;
import com.lms.course.application.port.CourseCatalog;
import com.lms.course.application.port.CourseRepository;
import com.lms.course.domain.Course;
import com.lms.course.domain.MemberRole;
import com.lms.identity.contracts.UserDirectory;
import com.lms.identity.contracts.UserSummary;
import com.lms.media.contracts.PublicImageLinks;
import com.lms.shared.kernel.NotFoundException;
import com.lms.shared.kernel.PageQuery;
import com.lms.shared.kernel.PageResult;

import java.net.URI;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/** Dữ liệu cho khách chưa đăng nhập: chỉ khóa đã xuất bản, không có nội dung bài và email. */
public class PublicCourseQuery {

    public record Card(UUID id, String title, String summary, String categoryName, URI coverUrl, String subject) {}

    public record LessonTitle(String title, String type) {}

    public record SectionOutline(String title, List<LessonTitle> lessons) {}

    public record Preview(UUID id, String title, String summary, String description, String categoryName,
                          URI coverUrl, List<String> instructors, boolean requiresCode,
                          List<SectionOutline> sections) {}

    private final CourseCatalog catalog;
    private final CourseRepository courses;
    private final CategoryStore categories;
    private final UserDirectory users;
    private final PublicImageLinks images;

    public PublicCourseQuery(CourseCatalog catalog, CourseRepository courses, CategoryStore categories,
                             UserDirectory users, PublicImageLinks images) {
        this.catalog = catalog;
        this.courses = courses;
        this.categories = categories;
        this.users = users;
        this.images = images;
    }

    public List<String> subjects() {
        return catalog.publishedSubjects();
    }

    public PageResult<Card> search(UUID categoryId, String subject, String text, PageQuery page) {
        var found = catalog.published(categoryId, subject, text, page);
        var names = categoryNames();
        return new PageResult<>(found.items().stream()
                .map(c -> new Card(c.id(), c.title(), c.summary(),
                        c.categoryId() == null ? null : names.get(c.categoryId()), cover(c.coverAssetId()), c.subject()))
                .toList(), found.page(), found.size(), found.total());
    }

    public Preview preview(UUID courseId) {
        var course = courses.findById(courseId).filter(Course::isPublished)
                .orElseThrow(() -> new NotFoundException("course_not_found", "Không tìm thấy khóa học"));
        var teachers = course.members().entrySet().stream()
                .filter(m -> m.getValue() == MemberRole.INSTRUCTOR)
                .map(Map.Entry::getKey).toList();
        var lessons = course.activeLessons();
        var sections = course.activeSections().stream()
                .map(section -> new SectionOutline(section.title(), lessons.stream()
                        .filter(l -> l.sectionId().equals(section.id()))
                        .map(l -> new LessonTitle(l.title(), l.content().type()))
                        .toList()))
                .toList();
        var intro = course.intro();
        return new Preview(course.id(), course.title(), intro.summary(), intro.description(),
                course.categoryId() == null ? null : categoryNames().get(course.categoryId()),
                cover(intro.coverAssetId()),
                users.findByIds(teachers).stream().map(UserSummary::displayName).sorted().toList(),
                course.enrollmentCode().isPresent(), sections);
    }

    private Map<UUID, String> categoryNames() {
        return categories.all().stream()
                .collect(Collectors.toMap(CategoryStore.Category::id, CategoryStore.Category::name));
    }

    private URI cover(UUID assetId) {
        return assetId == null ? null : images.linkTo(assetId).orElse(null);
    }
}
