package com.lms.identity.presentation.rest;

import com.lms.identity.application.query.RoleOverviewQuery;
import com.lms.identity.application.usecase.ChangeRolePermissionUseCase;
import com.lms.identity.contracts.CurrentUserProvider;
import com.lms.identity.domain.user.SystemRole;
import com.lms.shared.kernel.Permission;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/admin/roles")
class RoleController {

    record GrantRequest(@NotNull Boolean granted) {}

    private final RoleOverviewQuery roles;
    private final ChangeRolePermissionUseCase change;
    private final CurrentUserProvider currentUser;

    RoleController(RoleOverviewQuery roles, ChangeRolePermissionUseCase change, CurrentUserProvider currentUser) {
        this.roles = roles;
        this.change = change;
        this.currentUser = currentUser;
    }

    @GetMapping
    List<RoleOverviewQuery.Role> list() {
        return roles.execute();
    }

    @PutMapping("/{role}/permissions/{permission}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void set(@PathVariable SystemRole role, @PathVariable Permission permission,
             @Valid @RequestBody GrantRequest request) {
        change.execute(currentUser.require().id(), role, permission, request.granted());
    }
}
