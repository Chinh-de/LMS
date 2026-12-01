package com.lms.course.application.usecase;

import com.lms.course.application.port.CategoryStore;
import com.lms.shared.kernel.ForbiddenException;

import java.util.List;
import java.util.UUID;

public class CategoryUseCases {

    private final CategoryStore categories;

    public CategoryUseCases(CategoryStore categories) {
        this.categories = categories;
    }

    public List<CategoryStore.Category> list() {
        return categories.all();
    }

    public UUID create(boolean actorIsAdmin, String name) {
        requireAdmin(actorIsAdmin);
        var id = UUID.randomUUID();
        categories.add(new CategoryStore.Category(id, name.strip()));
        return id;
    }

    public void delete(boolean actorIsAdmin, UUID categoryId) {
        requireAdmin(actorIsAdmin);
        categories.delete(categoryId);
    }

    private static void requireAdmin(boolean admin) {
        if (!admin) {
            throw new ForbiddenException("admin_required", "Chỉ admin được quản lý danh mục");
        }
    }
}
