# AttributeConverter và enum lưu trong DB

[Mục lục ôn phỏng vấn](../INTERVIEW.md) · [AuthFieldTypeConverter.java](AuthFieldTypeConverter.java)

**Tình huống** — Nếu đổi thứ tự enum thì dữ liệu cũ có bị đọc sai không?

## Trả lời trong 30 giây

> Converter ánh xạ số nghiệp vụ cố định bằng getValue và fromValue. Khi giữ nguyên các số, thứ tự khai báo không tác động đến ý nghĩa dữ liệu.

## Lần theo code

```text
USERNAME ↔ 1 | EMAIL ↔ 2 | PHONE ↔ 3
```

`@Converter(autoApply = true)` cho JPA áp dụng converter với thuộc tính tương ứng. Hai chiều giữ nguyên null. Số chưa biết khiến fromValue ném IllegalArgumentException.

## Câu hỏi đào sâu

**Khác gì với EnumType.ORDINAL?**

Ordinal dùng vị trí khai báo. Chèn một hằng ở giữa có thể đổi ý nghĩa số đã lưu. Mã số tường minh cần được giữ ổn định qua các lần phát hành.

## Tự kiểm tra

Kiểm thử chuyển hai chiều cho từng hằng, thêm null và một mã chưa biết. Đừng giả định converter của JPA kiểm soát cách Jackson đọc JSON.
