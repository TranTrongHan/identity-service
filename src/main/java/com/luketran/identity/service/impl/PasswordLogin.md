# Đăng nhập và noRollbackFor

[Mục lục ôn phỏng vấn](../../INTERVIEW.md) · [IdentityServiceImpl.java](IdentityServiceImpl.java)

**Tình huống** — Nếu đăng nhập sai ném RuntimeException, làm sao bộ đếm vẫn tăng?

## Trả lời trong 30 giây

> loginByPassword đặt noRollbackFor cho AuthenticationException nghiệp vụ của Identity. Khi sai mật khẩu, service ghi bộ đếm dưới danh tính SYSTEM rồi ném lỗi. HTTP vẫn trả 401 trong khi transaction có thể commit bộ đếm.

## Lần theo code

```text
App → AccountAuth → Account → kiểm tra khóa → BCrypt → quyền app → session
```

Đăng nhập thành công chuyển actor sang UUID, tạo token, đặt lại trạng thái sai và tạo hoặc gia hạn phiên. Lúc đang khóa, kể cả mật khẩu đúng cũng bị từ chối.

## Câu hỏi đào sâu

**Vì sao không dùng noRollbackFor cho mọi exception?**

Các lỗi khác có thể để lại trạng thái dang dở. Ngay cả rule hiện tại cũng áp dụng cho mọi thay đổi trước AuthenticationException trong transaction, nên cần giữ nhánh lỗi nhỏ. Xem [Spring rollback rules](https://docs.spring.io/spring-framework/reference/data-access/transaction/declarative/rolling-back.html).

## Tự kiểm tra

Thử dự đoán DB sau ba lần sai, một lần đúng khi còn khóa và một lần đúng sau khi hết khóa. Đọc lại DB trong transaction khác.
