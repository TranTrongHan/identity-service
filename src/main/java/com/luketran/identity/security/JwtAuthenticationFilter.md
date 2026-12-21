# Xác thực Bearer và lựa chọn issuer

[Mục lục ôn phỏng vấn](../INTERVIEW.md) · [JwtAuthenticationFilter.java](JwtAuthenticationFilter.java)

**Tình huống** — Có được đọc iss trước khi kiểm tra chữ ký không?

## Trả lời trong 30 giây

> Có thể dùng iss làm gợi ý tìm cấu hình tin cậy. Chỉ sử dụng danh tính và scope sau khi xác minh. Hiện filter tra app trong DB rồi dùng JJWT và tạo UsernamePasswordAuthenticationToken.

## Lần theo code

```text
Bearer → đọc iss → AppRepository → xác minh → id + scope → SecurityContext
```

Filter hiện đọc JSON thủ công, bắt Exception rộng và còn ngoại lệ bypassUserIds. Các điểm này thuộc phạm vi thay thế ở bước 6. Chính sách đích yêu cầu từ chối token hết hạn và giới hạn issuer cho từng nhóm API.

## Câu hỏi đào sâu

**Tại sao admin của app khác phải nhận 401 ở Admin?**

Theo thiết kế đích, Admin chỉ chấp nhận token IDENTITY. Với IDENTITY hợp lệ nhưng thiếu admin, bước phân quyền mới trả 403. Đây là yêu cầu sắp triển khai.

## Tự kiểm tra

So sánh principal String hiện tại với Jwt của Resource Server. Tìm chỗ ép kiểu ở IdentityController và chỗ đọc authentication.getName() ở IdentityAuditor.
