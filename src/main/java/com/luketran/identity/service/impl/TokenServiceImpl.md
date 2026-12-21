# JJWT, Nimbus và chính sách thuật toán

[Mục lục ôn phỏng vấn](../../INTERVIEW.md) · [TokenServiceImpl.java](TokenServiceImpl.java)

**Tình huống** — Comment ghi HS256 nhưng token tích hợp lại là HS512. Tin vào đâu?

## Trả lời trong 30 giây

> TokenServiceImpl gọi Keys.hmacShaKeyFor trên byte UTF-8 rồi signWith(key). Với JJWT 0.12.6, thuật toán tự chọn tùy khóa. Lab kiểm tra header sau khi Nimbus đã xác minh bằng thuật toán mong đợi.

## Lần theo code

```text
31 byte → từ chối
32–47 → HS256 | 48–63 → HS384 | từ 64 → HS512
```

Test biên dùng 31, 32, 47, 48, 63, 64 và 128 byte. Hai app trong integration test đều login được với HS512. Kết quả này chưa ép mọi app tương lai dùng HS512. Xem [JJWT Keys](https://github.com/jwtk/jjwt/blob/0.12.6/api/src/main/java/io/jsonwebtoken/security/Keys.java#L59).

## Câu hỏi đào sâu

**Tại sao decoder phải có chính sách riêng?**

Header đến từ client. Decoder cần giới hạn thuật toán theo cấu hình đáng tin cậy và kiểm tra issuer, thời hạn, danh tính. [RFC 8725 §3.1](https://www.rfc-editor.org/rfc/rfc8725#section-3.1).

## Tự kiểm tra

Đọc JwtAlgorithmCompatibilityTest. Giải thích riêng ba ca cùng byte sai thuật toán, sai khóa và đúng khóa sai issuer. Khi ép HS512, cập nhật test cho chính sách mới.
