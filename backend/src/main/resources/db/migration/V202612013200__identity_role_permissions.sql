-- Chỉ lưu chỗ khác mặc định trong mã; bảng rỗng nghĩa là mọi vai trò dùng quyền mặc định
create table identity.role_permissions (
    role       varchar(20) not null,
    permission varchar(40) not null,
    granted    boolean     not null,
    primary key (role, permission)
);
