# Pagination và DTO ở biên HTTP

[Mục lục ôn phỏng vấn](../../INTERVIEW.md) · [BaseFilterRequest.java](BaseFilterRequest.java)

**Tình huống** — Trang 3 với size 10 bắt đầu từ dòng nào?

## Trả lời trong 30 giây

> Identity nhận page từ 1 rồi tính offset từ 0. Trang 3 có offset 20. BaseFilterRequest mặc định page 1, size 10 và chỉ lấy ACTIVE.

## Lần theo code

```text
page=3 → (max(3, 1) − 1) × 10 → offset=20
```

`getOffset()` chặn page dưới 1 trong phép tính. Cần xem riêng validation của size và thứ tự sắp xếp. DTO response Identity dùng items và total, khác content và totalElements ở Core.

## Câu hỏi đào sâu

**Vì sao phân trang cần thứ tự ổn định?**

Nếu các dòng có cùng giá trị sắp xếp, thêm tiêu chí phụ duy nhất giúp thứ tự xác định. Thay đổi dữ liệu giữa hai request vẫn có thể dịch offset.

## Tự kiểm tra

Thử page 0, 1, 3 và size 10. Với 23 dòng, trang cuối có bao nhiêu items, total và totalPages?
