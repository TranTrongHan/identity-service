package com.luketran.identity.service;

import java.util.UUID;

public interface AccountLogoutService {
    /**
     * Kiểm tra phiên bản JWT của tài khoản hiện tại, không thay đổi trạng thái đăng xuất.
     */
    boolean checkForceLogout(UUID accountId, long tokenVersion);

    /**
     * Tăng phiên bản và thu hồi toàn bộ phiên của tài khoản.
     */
    void createForceLogout(UUID accountId);
}
