# Force Logout và giới hạn thu hồi JWT

[Mục lục ôn phỏng vấn](../../INTERVIEW.md) · [AccountLogoutServiceImpl.java](AccountLogoutServiceImpl.java)

**Tình huống** — Xóa refresh session có vô hiệu hóa JWT đã phát hành ngay không?

## Trả lời trong 30 giây

> Xóa phiên chặn refresh. Identity tăng `tokenVersion` để client nhận biết JWT cũ. Sample chỉ xác minh JWT cục bộ nên vẫn có thể chấp nhận JWT đó tới khi hết hạn cộng clock skew.

## Lần theo code

```text
PUT quản trị → khóa Account → tăng tokenVersion và xóa mọi phiên → commit
GET /Identity/ForceLogout → so sánh tokenVersion trong JWT và Account
```

GET trả `true` nếu phiên bản khác nhau hoặc tài khoản không còn hoạt động do bị xóa. Kiểm tra nhiều lần hay đăng nhập lại ở thiết bị khác đều không làm JWT cũ hợp lệ trở lại theo phép so sánh này.

## Câu hỏi đào sâu

**Refresh chạy đồng thời với Force Logout thì sao?**

Hai transaction cùng khóa hàng Account. Nếu refresh lấy khóa trước, JWT vừa cấp mang phiên bản cũ. Nếu thu hồi lấy khóa trước, refresh đọc lại phiên sau khi lấy khóa và trả `401 SESSION_INVALID`.

## Tự kiểm tra

Vì sao cùng JWT nhận `200` tại `/hello`, `data: true` tại `/Identity/ForceLogout`, còn refresh token đi kèm nhận `401`?
