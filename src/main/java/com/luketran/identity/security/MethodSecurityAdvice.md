# Method security và thứ tự ControllerAdvice

[Mục lục ôn phỏng vấn](../INTERVIEW.md) · [MethodSecurityAdvice.java](MethodSecurityAdvice.java)

**Tình huống** — Tại sao từ chối quyền ở @PreAuthorize có thể bị trả thành 500?

## Trả lời trong 30 giây

> Trong luồng MVC, advice bắt Exception quá rộng có thể xử lý cả lỗi phân quyền. MethodSecurityAdvice có ưu tiên cao và ném lại hai kiểu lỗi Security để ExceptionTranslationFilter xử lý khi lỗi thoát khỏi MVC.

## Lần theo code

```text
Request đã xác thực → @PreAuthorize từ chối → advice ném lại → denied handler → 403
```

Phân biệt `org.springframework.security.access.AccessDeniedException` với exception nghiệp vụ cùng tên của Identity. Advice này chỉ nhắm các lớp Spring Security.

## Câu hỏi đào sâu

**Có phải mọi lỗi 403 đều qua advice?**

Không. Nếu filter chặn trước DispatcherServlet, MVC advice không tham gia. Khi controller đã được gọi, cơ chế xử lý exception của MVC mới liên quan.

## Tự kiểm tra

Đọc `adminRequiresAdminAuthority` và `adminRequiresAuthentication`. Thử giải thích sự khác biệt giữa 401, 403 và lỗi không dự kiến 500.
