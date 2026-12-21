# Flyway, Hibernate validate và partial index

[Mục lục ôn phỏng vấn](../INTERVIEW.md) · [V6__create_indexes.sql](../../../../../resources/db/migration/V6__create_indexes.sql)

**Tình huống** — Vì sao dùng cả migration lẫn ddl-auto validate?

## Trả lời trong 30 giây

> Flyway áp dụng thay đổi schema theo phiên bản. Hibernate kiểm tra sự tương thích giữa mapping và schema. Những ràng buộc nghiệp vụ như chỉ có một phiên active cho cặp account và app cần kiểm tra bằng SQL và test riêng.

## Lần theo code

```text
Database mới → Flyway V1–V6 → Hibernate validate → integration test
```

V6 dùng unique index có điều kiện `WHERE deleted_at IS NULL`. Bản ghi đã soft delete nằm ngoài tập được kiểm tra. Baseline mới dành cho DB mới, không áp trực tiếp lên DB lịch sử.

## Câu hỏi đào sâu

**Hai request cùng kiểm tra chưa có phiên rồi cùng insert thì sao?**

Cả hai có thể đọc cùng trạng thái ban đầu. Unique index bảo vệ dữ liệu khi ghi, còn ứng dụng phải định nghĩa cách xử lý xung đột.

## Tự kiểm tra

Trong DB test riêng, dự đoán kết quả hai lần tạo cùng cặp khóa trước và sau khi đánh dấu bản ghi đầu đã xóa.
