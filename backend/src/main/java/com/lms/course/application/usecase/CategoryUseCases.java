package com.lms.course.application.usecase;

import com.lms.course.application.port.CategoryStore;
import com.lms.identity.contracts.UserPermissions;
import com.lms.shared.kernel.ForbiddenException;
import com.lms.shared.kernel.Permission;

import java.util.List;
import java.util.UUID;

public class CategoryUseCases {

    private final CategoryStore categories;
    private final UserPermissions permissions;

    public CategoryUseCases(CategoryStore categories, UserPermissions permissions) {
        this.categories = categories;
        this.permissions = permissions;
    }

    public List<CategoryStore.Category> list() {
        return categories.all();
    }

    public UUID create(UUID actorId, String name) {
        requirePermission(actorId);
        var id = UUID.randomUUID();
        categories.add(new CategoryStore.Category(id, name.strip()));
        return id;
    }

    public void delete(UUID actorId, UUID categoryId) {
        requirePermission(actorId);
        categories.delete(categoryId);
    }

    private void requirePermission(UUID actorId) {
        if (!permissions.allows(actorId, Permission.CATEGORY_MANAGE)) {
            throw new ForbiddenException("admin_required", "Chỉ admin được quản lý danh mục");
        }
    }
}
