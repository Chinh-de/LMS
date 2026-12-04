package com.lms.course.application.usecase;

import java.util.List;
import java.util.UUID;

/** Xem và quản lý danh mục khóa học. */
public interface ManageCategories {

    record Category(UUID id, String name) {}

    List<Category> list();

    UUID create(UUID actorId, String name);

    void delete(UUID actorId, UUID categoryId);
}
