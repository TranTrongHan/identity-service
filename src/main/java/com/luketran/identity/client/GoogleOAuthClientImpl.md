# Google OAuth và ranh giới kiểm thử

[Mục lục ôn phỏng vấn](../INTERVIEW.md) · [GoogleOAuthClientImpl.java](GoogleOAuthClientImpl.java)

**Tình huống** — Login Google thành công trong integration test chứng minh điều gì?

## Trả lời trong 30 giây

> Client chịu trách nhiệm đổi authorization code lấy access token Google và gọi userinfo. Identity dùng thông tin nhận được để xử lý account và cấp token riêng. Integration test thay client bên ngoài bằng mock.

## Lần theo code

```text
Authorization URL → Google → code → exchange → userinfo → Identity JWT
```

`getGoogleAuthUrl` lưu state theo app, redirect URI và hạn 10 phút. `loginByGoogleWithAccess` kiểm tra cấu hình app và domain nếu được thiết lập. Token của Google và JWT nội bộ có vai trò khác nhau.

## Câu hỏi đào sâu

**Lưu state đã đủ chưa?**

Cần kiểm tra nơi đối chiếu state với phiên khởi tạo và xử lý dùng lại. Việc test state được lưu chưa chứng minh phía callback đã đối chiếu. Xem [RFC 6749 §10.12](https://www.rfc-editor.org/rfc/rfc6749#section-10.12).

## Tự kiểm tra

Phân biệt hai test `googleAuthorizationUrlUsesPersistedState` và `googleLoginReturnsTokensForTheNewAccount`. Liệt kê phần trao đổi HTTP với Google mà mock chưa kiểm tra.
