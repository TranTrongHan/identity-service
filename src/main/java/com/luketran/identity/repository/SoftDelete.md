# Dirty checking và soft delete

[Mục lục ôn phỏng vấn](../INTERVIEW.md) · [AppRepository.java](AppRepository.java)

**Tình huống** — Tại sao xóa app chỉ gọi markDeleted mà không thấy DELETE?

## Trả lời trong 30 giây

> AppServiceImpl lấy entity đang hoạt động rồi thay đổi deletedAt trong transaction. Hibernate ghi thay đổi khi flush. Query danh sách lọc deletedAt để loại bản ghi đó.

## Lần theo code

```text
findById → managed App → markDeleted(Instant.now()) → flush → UPDATE
```

Flush đồng bộ thay đổi xuống database trong transaction. Rollback vẫn có thể hủy thay đổi. Nếu entity đã detached thì sửa field trên instance đó không tự cập nhật DB.

## Câu hỏi đào sâu

**Có thể dùng lại code của app đã xóa không?**

Phải kiểm tra unique constraint cụ thể. Index chỉ áp dụng cho dòng active của role không chứng minh app code cũng có quy tắc đó.

## Tự kiểm tra

Đọc `adminCanCreateListUpdateAndSoftDeleteApp`. Vì sao test cần kiểm tra cả danh sách API lẫn dòng DB và created_by?
