# SecurityFilterChain, Stateless và CSRF

[Mục lục ôn phỏng vấn](../INTERVIEW.md) · [SecurityConfig.java](SecurityConfig.java)

**Tình huống** — Vì sao có account_session trong DB dù cấu hình STATELESS?

## Trả lời trong 30 giây

> STATELESS điều khiển cách Spring Security lưu và lấy SecurityContext. account_session phục vụ nghiệp vụ refresh. Mỗi request vào API cần xác thực vẫn phải cung cấp thông tin phù hợp.

## Lần theo code

```text
JWT filter → AuthorizationFilter → MVC → @PreAuthorize
```

Chain hiện tắt Basic, form login và CSRF. Cấu hình này dựa trên cách truyền Bearer qua header. Khi thay đổi sang credential trình duyệt tự gửi, cần đánh giá lại CSRF. Xem [Spring Security CSRF](https://docs.spring.io/spring-security/reference/7.0/servlet/exploits/csrf.html).

## Câu hỏi đào sâu

**permitAll có bỏ qua filter không?**

Không. Filter cũ dùng shouldNotFilter cho các endpoint nhất định. Kế hoạch mới tách một chain public không bật xác thực Bearer để refresh không bị access token hết hạn chặn trước.

## Tự kiểm tra

So sánh POST refresh khi thiếu access token và khi mang Bearer hết hạn. Trong cả hai ca nghiệp vụ vẫn cần xác minh refresh token.
