# Transaction, khóa dòng và khởi tạo admin

[Mục lục ôn phỏng vấn](../INTERVIEW.md) · [SetupService.java](SetupService.java)

**Tình huống** — Hai instance nhận yêu cầu tạo admin đầu tiên cùng lúc thì sao?

## Trả lời trong 30 giây

> Cả hai giao dịch dùng SELECT FOR UPDATE trên cùng dòng setup_state. Giao dịch lấy khóa sau kiểm tra lại trạng thái. App, account và quyền admin được ghi cùng giao dịch để tránh khởi tạo dở dang.

## Lần theo code

```text
A giữ khóa → tạo dữ liệu → commit → 204
B đợi khóa → thấy initialized_at đã có → 403
```

Setup dùng JdbcTemplate để khóa và gọi các service JPA trong `@Transactional`. Chỉ kiểm tra cờ trong bộ nhớ không đồng bộ được nhiều process. Dòng singleton phải tồn tại từ migration.

## Câu hỏi đào sâu

**Nếu bước cấp quyền thất bại thì sao?**

Lỗi runtime thoát khỏi transaction khiến các ghi trước đó rollback. Bài test tạo constraint tạm để buộc bước cấp quyền thất bại, sau đó kiểm tra các bảng trống.

## Tự kiểm tra

Trong `IdentityIntegrationTest.initializeIdentity`, tìm CyclicBarrier. Giải thích vì sao test kiểm tra tập {204, 403} thay vì gán trước request nào thắng.
