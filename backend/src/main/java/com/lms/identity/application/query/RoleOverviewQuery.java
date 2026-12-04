package com.lms.identity.application.query;

import com.lms.identity.application.usecase.AccountRole;
import com.lms.identity.contracts.UserStatistics;
import com.lms.identity.domain.user.SystemRole;
import com.lms.shared.kernel.Permission;

import java.util.Arrays;
import java.util.List;

public class RoleOverviewQuery implements ViewRoleOverview {

    private final RolePolicy policy;
    private final UserStatistics statistics;

    public RoleOverviewQuery(RolePolicy policy, UserStatistics statistics) {
        this.policy = policy;
        this.statistics = statistics;
    }

    @Override
    public List<Result> execute() {
        var counts = statistics.count().byRole();
        var fixed = Arrays.stream(Permission.values()).filter(RolePolicy::fixed).toList();
        return Arrays.stream(SystemRole.values())
                .map(role -> new Result(AccountRole.valueOf(role.name()), counts.getOrDefault(role.name(), 0L),
                        policy.permissionsOf(role), fixed))
                .toList();
    }
}
