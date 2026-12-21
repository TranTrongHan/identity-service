# ConfigurationProperties và điều kiện mở Setup

[Mục lục ôn phỏng vấn](../INTERVIEW.md) · [SetupProperties.java](SetupProperties.java)

**Tình huống** — Điều gì xảy ra khi thiếu thời hạn khởi tạo?

## Trả lời trong 30 giây

> Spring bind cấu hình identity.setup vào SetupProperties. check() yêu cầu bật tính năng, có thời điểm hết hạn trong tương lai và secret hợp lệ. Thiếu một điều kiện thì từ chối.

## Lần theo code

```text
identity.setup → enabled + secret + expiresAt → check()
```

`Instant.now().isBefore(expiresAt)` loại cả trường hợp bằng thời điểm hết hạn. `MessageDigest.isEqual` so sánh byte UTF-8 của giá trị nhận được và secret đã cấu hình.

## Câu hỏi đào sâu

**Vì sao kiểm tra hai lần?**

Request có thể đợi khóa database lâu đến mức secret hết hạn. SetupService kiểm tra lại sau khi lấy khóa. Cờ đã khởi tạo nằm trong DB để tồn tại qua restart.

## Tự kiểm tra

Mở `SetupPropertiesTest`. Đối chiếu các trường hợp thiếu cấu hình, hết hạn, sai secret và hợp lệ. Không đưa secret vào log.
