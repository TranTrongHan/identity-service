# BCrypt, salt và giới hạn byte

[Mục lục ôn phỏng vấn](../INTERVIEW.md) · [PasswordHelper.java](PasswordHelper.java)

**Tình huống** — Vì sao hai lần encode cùng mật khẩu cho hai chuỗi khác nhau?

## Trả lời trong 30 giây

> BCrypt sinh salt cho từng lần encode. Khi xác minh, matches dùng thông tin trong chuỗi hash đã lưu. Identity ghép thêm secret của từng tài khoản vào đầu vào trước khi gọi encoder.

## Lần theo code

```text
rawPassword + secretKey → BCrypt.encode → stored hash
rawPassword + secretKey + stored hash → matches → boolean
```

Setup dành 15 byte ASCII cho phần nối và giới hạn mật khẩu ở 57 byte UTF-8. Ký tự có dấu có thể chiếm nhiều byte. Kiểm tra tất cả đường tạo và đổi mật khẩu khi thay đổi giới hạn.

## Câu hỏi đào sâu

**Secret của account có phải pepper tách biệt không?**

Secret hiện nằm cùng cơ sở dữ liệu với account. Khi phỏng vấn cần phân biệt với pepper được quản lý bên ngoài kho mật khẩu theo [OWASP Password Storage](https://cheatsheetseries.owasp.org/cheatsheets/Password_Storage_Cheat_Sheet.html#peppering).

## Tự kiểm tra

So sánh kết quả encode hai lần trong unit test, dùng matches kiểm tra cả hai. Thử biên 57 và 58 byte ở Setup với dữ liệu giả.
