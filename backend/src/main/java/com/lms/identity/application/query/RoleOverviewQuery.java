package com.lms.identity.application.query;

import com.lms.identity.contracts.UserStatistics;
import com.lms.identity.domain.user.SystemRole;
import com.lms.shared.kernel.Permission;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

/** Bảng vai trò và quyền cho trang quản trị. */
public class RoleOverviewQuery {

    public record Role(SystemRole role, long users, Set<Permission> permissions, List<Permission> fixed) {}

    private final RolePolicy policy;
    private final UserStatistics statistics;

    public RoleOverviewQuery(RolePolicy policy, UserStatistics statistics) {
        this.policy = policy;
        this.statistics = statistics;
    }

    public List<Role> execute() {
        var counts = statistics.count().byRole();
        var fixed = Arrays.stream(Permission.values()).filter(RolePolicy::fixed).toList();
        return Arrays.stream(SystemRole.values())
                .map(role -> new Role(role, counts.getOrDefault(role.name(), 0L), policy.permissionsOf(role), fixed))
                .toList();
    }
}
