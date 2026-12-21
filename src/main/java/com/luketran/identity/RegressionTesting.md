# Integration test với PostgreSQL tạm

[Mục lục ôn phỏng vấn](INTERVIEW.md) · [IdentityApplication.java](IdentityApplication.java)

**Tình huống** — Vì sao mvn test xanh chưa đủ để xác nhận luồng login?

## Trả lời trong 30 giây

> IdentityIntegrationTest có điều kiện IDENTITY_IT_PORT. Script verify-identity.ps1 tạo PostgreSQL tạm, thiết lập môi trường rồi kiểm tra báo cáo Surefire để phát hiện integration test bị bỏ qua.

## Lần theo code

```text
Script → initdb → database tạm → Flyway → HTTP server random port → báo cáo → dừng DB
```

Test gọi HTTP thật qua RestClient trên loopback. Khóa thử nghiệm được sinh riêng. Hai ca cần phân biệt là ký JWT trong unit test và gọi login để xác minh bằng Nimbus sau khi server cấp token.

## Câu hỏi đào sâu

**Phần nào được giả lập?**

GoogleOAuthClient được thay bằng mock. Login qua mật khẩu, các truy vấn PostgreSQL và xử lý JWT nội bộ đi qua code của ứng dụng.

## Tự kiểm tra

Chạy `./verify-identity.ps1` tại root Identity. Đọc riêng số test, errors, failures và skipped của IdentityIntegrationTest. Lỗi ràng buộc simulate_failure do test rollback chủ động tạo.
