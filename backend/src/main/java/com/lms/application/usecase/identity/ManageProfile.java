package com.lms.application.usecase.identity;

import java.util.UUID;

/** Việc mỗi người tự làm trên tài khoản của mình. */
public interface ManageProfile {

    void rename(UUID userId, String displayName);

    void changePassword(UUID userId, String currentPassword, String newPassword);
}
