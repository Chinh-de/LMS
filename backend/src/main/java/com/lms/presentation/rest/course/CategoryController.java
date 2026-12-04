package com.lms.presentation.rest.course;

import com.lms.application.usecase.course.ManageCategories;
import com.lms.application.api.identity.CurrentUserProvider;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
class CategoryController {

    record CategoryRequest(@NotBlank @Size(max = 100) String name) {}

    record CreatedResponse(UUID id) {}

    record CategoryResponse(UUID id, String name) {}

    private final ManageCategories categories;
    private final CurrentUserProvider currentUser;

    CategoryController(ManageCategories categories, CurrentUserProvider currentUser) {
        this.categories = categories;
        this.currentUser = currentUser;
    }

    @GetMapping("/api/v1/categories")
    List<CategoryResponse> list() {
        return categories.list().stream().map(c -> new CategoryResponse(c.id(), c.name())).toList();
    }

    @PostMapping("/api/v1/admin/categories")
    @ResponseStatus(HttpStatus.CREATED)
    CreatedResponse create(@Valid @RequestBody CategoryRequest request) {
        return new CreatedResponse(categories.create(currentUser.require().id(), request.name()));
    }

    @DeleteMapping("/api/v1/admin/categories/{categoryId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void delete(@PathVariable UUID categoryId) {
        categories.delete(currentUser.require().id(), categoryId);
    }
}
