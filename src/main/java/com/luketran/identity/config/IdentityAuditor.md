# AuditorAware và vòng đời transaction

[Mục lục ôn phỏng vấn](../INTERVIEW.md) · [IdentityAuditor.java](IdentityAuditor.java)

**Tình huống** — Lúc login chưa có Bearer token, ai điền createdBy?

## Trả lời trong 30 giây

> Identity bind actor theo transaction để Hibernate còn đọc được khi flush. Setup dùng BOOTSTRAP, nghiệp vụ hệ thống dùng SYSTEM và login thành công dùng UUID. Nếu chưa bind, auditor lấy `accountId` qua `CurrentUserProvider` từ JWT đã xác thực.

## Lần theo code

```text
SYSTEM → cập nhật TransactionActor.value → UUID → flush → kết thúc transaction
```

`bindSynchronizedResource` gắn một holder duy nhất. Khi Google login đổi actor, code cập nhật giá trị bên trong holder. Gắn lại nhiều lần từng khiến actor trước đó được khôi phục ngoài ý muốn.

## Câu hỏi đào sâu

**Tại sao xóa actor ngay sau save có thể sai?**

Callback update có thể chạy lúc flush sau khi service hoàn thành phần logic chính. Actor phải còn đúng tại thời điểm callback và được dọn sau giao dịch.

## Tự kiểm tra

Đọc `loginAndRefreshAuditTheSessionOwner`. Dự đoán actor nếu cùng thread xử lý một giao dịch mới sau khi giao dịch trước rollback.
