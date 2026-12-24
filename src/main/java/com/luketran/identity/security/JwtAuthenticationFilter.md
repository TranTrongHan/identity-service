# Xác thực Bearer và lựa chọn issuer

[Mục lục ôn phỏng vấn](../INTERVIEW.md) · [AppAuthenticationManagerResolver.java](AppAuthenticationManagerResolver.java)

**Tình huống** — Có được đọc iss trước khi kiểm tra chữ ký không?

## Trả lời trong 30 giây

> Có thể dùng iss làm gợi ý tìm cấu hình tin cậy. Chỉ sử dụng danh tính và scope sau khi xác minh. Spring Security dùng `BearerTokenAuthenticationFilter` và `JwtAuthenticationProvider` để xác thực và tạo `JwtAuthenticationToken`.

## Lần theo code

```text
Bearer → đọc iss → AppRepository → xác minh → id + scope → SecurityContext
```

Admin luôn tra App `IDENTITY`. ForceLogout tra App theo `iss`. Cả hai dùng `AppJwtDecoderFactory` để xác minh HS512 và các claim, kể cả thời hạn với `clock-skew` đã cấu hình.

## Câu hỏi đào sâu

**Tại sao admin của app khác phải nhận 401 ở Admin?**

Admin chỉ chấp nhận token IDENTITY. Với IDENTITY hợp lệ nhưng thiếu admin, bước phân quyền mới trả 403.

## Tự kiểm tra

Theo dõi `CurrentUserProvider` trong `IdentityController` và `IdentityAuditor`. Vì sao cả hai đều lấy `id` từ JWT đã xác thực?
