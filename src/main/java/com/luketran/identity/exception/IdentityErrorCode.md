# Business exception và hợp đồng lỗi MVC

[Mục lục ôn phỏng vấn](../INTERVIEW.md) · [IdentityErrorCode.java](IdentityErrorCode.java)

**Tình huống** — Một API trả 401 khi sai mật khẩu, API khác trả 401 khi thiếu JWT. JSON có giống nhau chưa?

## Trả lời trong 30 giây

> Ở mốc 6.3.2.1, lỗi nghiệp vụ qua Hantran Web dùng meta/data. Hai handler trong filter cũ vẫn ghi success/error. Client cần biết ranh giới này cho đến khi hoàn tất migration.

## Lần theo code

```text
AuthenticationException nghiệp vụ → BaseException → Hantran Web
Bearer thiếu → SecurityConfig → lambda trả lỗi
```

`IdentityErrorCode` triển khai ErrorCode. `withMessage` trả record riêng để giữ code cố định. Chọn thông báo công khai và tránh dữ liệu nhạy cảm trong message.

## Câu hỏi đào sâu

**Vì sao lỗi validation cần field mà không cần giá trị bị từ chối?**

Client cần biết vị trí cần sửa. Giá trị gốc có thể là mật khẩu. Web trả field và message, không cần gửi lại dữ liệu đầu vào.

## Tự kiểm tra

So sánh `invalidCredentialsPayloadReturnsFieldErrorsWithoutValues`, `duplicateUsernameReturnsBusinessError` và `securityError` trong IdentityIntegrationTest.
