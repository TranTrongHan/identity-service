# Force Logout và giới hạn thu hồi JWT

[Mục lục ôn phỏng vấn](../../INTERVIEW.md) · [AccountLogoutServiceImpl.java](AccountLogoutServiceImpl.java)

**Tình huống** — Xóa refresh session có vô hiệu hóa JWT đã phát hành ngay không?

## Trả lời trong 30 giây

> Xóa phiên ngăn refresh. JWT đã phát hành có thể tiếp tục được chấp nhận tới khi hết hạn nếu API chỉ kiểm tra chữ ký và thời gian. Identity hiện thêm cờ account_logout để client kiểm tra.

## Lần theo code

```text
Admin yêu cầu logout → xóa phiên + ghi cờ
checkForceLogout → đọc cờ → nếu có thì xóa và trả true
```

`isForceLoggedOut` chỉ đọc, còn `checkForceLogout` tiêu thụ cờ. Dù endpoint kiểm tra của tài khoản dùng GET, lần đọc đầu có thể đổi kết quả lần sau.

## Câu hỏi đào sâu

**tokenVersion đã hoạt động chưa?**

Cột đã có trong schema. Việc phát hành version và kiểm tra version ở nơi chấp nhận JWT vẫn là kế hoạch bước 7. Phải cân nhắc thời gian dữ liệu cache có thể cũ.

## Tự kiểm tra

Mô tả hai client cùng kiểm tra một flag và trường hợp client không kiểm tra. Tách tiêu chí thu hồi refresh khỏi tiêu chí từ chối access token.
