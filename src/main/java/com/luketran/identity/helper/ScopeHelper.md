# RBAC, scope và quyền hiệu lực

[Mục lục ôn phỏng vấn](../INTERVIEW.md) · [ScopeHelper.java](ScopeHelper.java)

**Tình huống** — Role cho phép đọc và ghi nhưng account bị trừ quyền ghi thì JWT chứa gì?

## Trả lời trong 30 giây

> Identity tổng hợp quyền role và quyền cộng riêng của account, xử lý quyền bị trừ, mở rộng quyền con rồi loại lại các mã bị trừ trực tiếp. Chuỗi cuối được phát hành vào scope.

## Lần theo code

```text
Role {read, write} + override {+export, -write} → {read, export}
```

Ví dụ giả định cả ba mã có trong app. Mã như admin có thể được giữ dưới dạng scope ngoài danh mục. Các tập HashSet không bảo đảm thứ tự nên test theo tập hợp.

## Câu hỏi đào sâu

**Cha bao gồm con, con bao gồm cháu thì tự nhận cả ba không?**

Vòng lặp hiện thêm danh sách con trực tiếp của mỗi quyền trong effective. Không có bước duyệt đệ quy ở đây. Muốn khẳng định có cháu phải kiểm tra dữ liệu đầu vào đã được mở rộng chưa.

## Tự kiểm tra

Vẽ đồ thị A → B → C. Thử quyền đầu vào A, rồi A và -B, sau đó hai cha chung một con. Dự đoán tập đầu ra trước khi đọc code.
