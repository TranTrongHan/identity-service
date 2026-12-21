# Account, app và ranh giới quyền

[Mục lục ôn phỏng vấn](../INTERVIEW.md) · [AppAccess.java](AppAccess.java)

**Tình huống** — An là admin của app A thì có quyền tương tự ở app B không?

## Trả lời trong 30 giây

> AppAccess nối account với app và mang thông tin role, scope cho quan hệ đó. Khi cấp token, Identity tính quyền trong phạm vi app mà account đang đăng nhập.

## Lần theo code

```text
Account → AppAccess ← App
             ↓
          AppRole → AppRolePermission → AppPermission
```

Mỗi cặp account và app có tối đa một quyền truy cập đang hoạt động theo index V6. Token đã phát hành giữ bản chụp quyền tại lúc ký.

## Câu hỏi đào sâu

**Tại sao còn cần kiểm tra issuer khi xác thực?**

Hai app có thể dùng cùng tên quyền admin. Chính sách dự kiến cho API quản trị yêu cầu issuer IDENTITY trước khi xét authority. Filter cũ chưa đảm bảo ràng buộc này.

## Tự kiểm tra

Cho một account có hai AppAccess khác nhau. So sánh `iss` và `scope` của hai token, sau đó dự đoán kết quả admin theo chính sách đích.
