# SecurityFilterChain, Stateless và CSRF

[Mục lục ôn phỏng vấn](../INTERVIEW.md) · [SecurityConfig.java](SecurityConfig.java)

**Tình huống** — Vì sao có account_session trong DB dù cấu hình STATELESS?

## Trả lời trong 30 giây

> STATELESS điều khiển cách Spring Security lưu và lấy SecurityContext. account_session phục vụ nghiệp vụ refresh. Mỗi request vào API cần xác thực vẫn phải cung cấp thông tin phù hợp.

## Lần theo code

```text
Admin và ForceLogout → BearerTokenAuthenticationFilter → AuthorizationFilter → MVC → @PreAuthorize
```

Ba chain đều dùng STATELESS và tắt CSRF. Cấu hình này dựa trên cách truyền Bearer qua header. Khi thay đổi sang credential trình duyệt tự gửi, cần đánh giá lại CSRF. Xem [Spring Security CSRF](https://docs.spring.io/spring-security/reference/7.0/servlet/exploits/csrf.html).

## Câu hỏi đào sâu

**permitAll có bỏ qua filter không?**

Không. Public dùng chain riêng với matcher theo method và path, bỏ qua Bearer khi login hoặc refresh. Chain cuối chỉ cho phép `GET /Identity/ForceLogout` khi đã xác thực và từ chối mọi request còn lại.

## Tự kiểm tra

So sánh POST refresh khi thiếu access token và khi mang Bearer hết hạn. Trong cả hai ca nghiệp vụ vẫn cần xác minh refresh token.
