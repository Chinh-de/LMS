package com.lms.identity.presentation.rest;

import com.lms.identity.application.query.ViewRoleOverview;
import com.lms.identity.application.usecase.AccountRole;
import com.lms.identity.application.usecase.ChangeRolePermission;
import com.lms.identity.contracts.CurrentUserProvider;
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
import java.util.Set;

@RestController
@RequestMapping("/api/v1/admin/roles")
class RoleController {

    record GrantRequest(@NotNull Boolean granted) {}

    record RoleResponse(AccountRole role, long users, Set<Permission> permissions, List<Permission> fixed) {}

    private final ViewRoleOverview roles;
    private final ChangeRolePermission change;
    private final CurrentUserProvider currentUser;

    RoleController(ViewRoleOverview roles, ChangeRolePermission change, CurrentUserProvider currentUser) {
        this.roles = roles;
        this.change = change;
        this.currentUser = currentUser;
    }

    @GetMapping
    List<RoleResponse> list() {
        return roles.execute().stream()
                .map(r -> new RoleResponse(r.role(), r.users(), r.permissions(), r.fixed()))
                .toList();
    }

    @PutMapping("/{role}/permissions/{permission}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void set(@PathVariable AccountRole role, @PathVariable Permission permission,
             @Valid @RequestBody GrantRequest request) {
        change.execute(currentUser.require().id(), role, permission, request.granted());
    }
}
