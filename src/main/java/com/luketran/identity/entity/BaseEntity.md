# Mapped superclass, UUID và Instant

[Mục lục ôn phỏng vấn](../INTERVIEW.md) · [Account.java](Account.java)

**Tình huống** — Vì sao Account kế thừa BaseEntity còn Setting thì không?

## Trả lời trong 30 giây

> Các entity có UUID dùng chung mapping id, thời gian, actor và deletedAt. Setting có khóa tự nhiên kiểu String là code nên khai báo @Id riêng.

## Lần theo code

```text
BaseEntity → Account → bảng account
Setting.code → khóa chính của bảng setting
```

Mapped superclass đưa các cột vào bảng entity con. Migration V1 dùng timestamptz cho các mốc thời gian. `Instant` giữ thời điểm để có thể hiển thị tùy múi giờ.

## Câu hỏi đào sâu

**deletedAt có tự loại bản ghi khỏi mọi query không?**

Không. Cần xem điều kiện query. Identity dùng các repository method có hậu tố AndDeletedAtIsNull.

## Tự kiểm tra

Tìm một field kế thừa trong Account bằng cách đối chiếu BaseEntity và V1. Sau đó giải thích vì sao không dùng BaseEntity làm root entity cho JPQL.
