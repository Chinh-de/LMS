package com.lms.identity.infrastructure.persistence;

import com.lms.identity.application.port.RolePermissionStore;
import com.lms.identity.domain.user.SystemRole;
import com.lms.shared.kernel.Permission;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.util.EnumMap;
import java.util.Map;

@Repository
class JdbcRolePermissionStore implements RolePermissionStore {

    private final JdbcTemplate jdbc;

    JdbcRolePermissionStore(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public Map<Permission, Boolean> overrides(SystemRole role) {
        var result = new EnumMap<Permission, Boolean>(Permission.class);
        jdbc.query("select permission, granted from identity.role_permissions where role = ?",
                row -> {
                    result.put(Permission.valueOf(row.getString("permission")), row.getBoolean("granted"));
                }, role.name());
        return result;
    }

    @Override
    public void set(SystemRole role, Permission permission, boolean granted) {
        jdbc.update("""
                insert into identity.role_permissions (role, permission, granted) values (?, ?, ?)
                on conflict (role, permission) do update set granted = excluded.granted""",
                role.name(), permission.name(), granted);
    }
}
