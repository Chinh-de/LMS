package com.lms.application.usecase.course;

import com.lms.application.port.course.CategoryStore;
import com.lms.application.api.identity.UserPermissions;
import com.lms.kernel.ForbiddenException;
import com.lms.kernel.Permission;

import com.lms.application.event.course.CategoryCreated;
import com.lms.application.event.course.CategoryDeleted;
import com.lms.application.shared.EventPublisher;
import com.lms.application.shared.UnitOfWork;

import java.time.Clock;
import java.util.List;
import java.util.UUID;

public class CategoryUseCases implements ManageCategories {

    private final CategoryStore categories;
    private final UserPermissions permissions;

    private final UnitOfWork unitOfWork;
    private final EventPublisher publisher;
    private final Clock clock;

    public CategoryUseCases(CategoryStore categories, UserPermissions permissions, UnitOfWork unitOfWork,
                            EventPublisher publisher, Clock clock) {
        this.unitOfWork = unitOfWork;
        this.publisher = publisher;
        this.clock = clock;
        this.categories = categories;
        this.permissions = permissions;
    }

    @Override
    public List<Category> list() {
        return categories.all().stream().map(c -> new Category(c.id(), c.name())).toList();
    }

    @Override
    public UUID create(UUID actorId, String name) {
        requirePermission(actorId);
        var id = UUID.randomUUID();
        return unitOfWork.execute(() -> {
            categories.add(new CategoryStore.Category(id, name.strip()));
            publisher.publish(List.of(new CategoryCreated(UUID.randomUUID(), clock.instant(), actorId,
                    name.strip())));
            return id;
        });
    }

    @Override
    public void delete(UUID actorId, UUID categoryId) {
        requirePermission(actorId);
        unitOfWork.execute(() -> {
            var existing = categories.all().stream().filter(c -> c.id().equals(categoryId)).findFirst();
            existing.ifPresent(category -> {
                categories.delete(categoryId);
                publisher.publish(List.of(new CategoryDeleted(UUID.randomUUID(), clock.instant(), actorId,
                        category.name())));
            });
            return null;
        });
    }

    private void requirePermission(UUID actorId) {
        if (!permissions.allows(actorId, Permission.CATEGORY_MANAGE)) {
            throw new ForbiddenException("admin_required", "Chỉ admin được quản lý danh mục");
        }
    }
}
