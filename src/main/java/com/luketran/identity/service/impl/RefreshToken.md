# Refresh token và vòng đời phiên

[Mục lục ôn phỏng vấn](../../INTERVIEW.md) · [AccountSessionServiceImpl.java](AccountSessionServiceImpl.java)

**Tình huống** — Tại sao API xác thực JWT mà vẫn có bảng account_session?

## Trả lời trong 30 giây

> Access token phục vụ request tới API. Refresh token trong Identity là UUID của phiên lưu tại server. Database cho phép tra cứu hạn phiên và thu hồi khả năng cấp access token tiếp theo.

## Lần theo code

```text
Login → createOrExtend(accountId, appId) → session ID
Refresh → kiểm tra phiên, account, app và quyền → cấp JWT → gia hạn
```

`IdentityServiceImpl.refreshToken` lấy danh tính từ session. `extend` đặt hạn mới theo thời điểm hiện tại và sessionLifetimeMinutes. Cùng UUID được trả lại. Đây là gia hạn phiên, chưa có rotation.

## Câu hỏi đào sâu

**Đăng nhập hai thiết bị có phiên độc lập không?**

`createOrExtend` tìm phiên theo account và app. Unique index chỉ cho phép một phiên chưa soft delete trên cặp đó. Cần thiết kế khác nếu muốn thu hồi riêng từng thiết bị.

## Tự kiểm tra

Dùng test `refreshExtendsSessionAndIssuesUsableAccessToken`. So sánh session ID, expired_at, quyền của JWT mới và phản hồi khi session không tồn tại.
