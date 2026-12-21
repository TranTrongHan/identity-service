# Auto-configuration và back-off theo bean

[Mục lục ôn phỏng vấn](../INTERVIEW.md) · [SecurityConfig.java](SecurityConfig.java)

**Tình huống** — Vì sao đã thêm Hantran Security mà lỗi 401 vẫn dùng JSON cũ?

## Trả lời trong 30 giây

> Điều kiện thiếu SecurityFilterChain chỉ nằm trên method tạo chain mặc định. Identity tự tạo chain nên Hantran bỏ qua method đó. Các bean handler có điều kiện riêng và vẫn có thể được đăng ký.

## Lần theo code

```text
ApplicationContext có handler Hantran → chain Identity vẫn gọi lambda cũ
```

Đăng ký bean và nối bean vào filter là hai bước. Identity đang dùng JwtAuthenticationFilter. Class BearerTokenAuthenticationFilter có trên classpath nhưng chưa tham gia chain.

## Câu hỏi đào sâu

**Nếu đặt điều kiện thiếu chain lên cả class thì sao?**

Khi consumer tự tạo chain, các method tạo bean còn lại trong configuration đó cũng bị bỏ qua. Đặt điều kiện riêng cho phép thay thế từng phần.

## Tự kiểm tra

Xem `registersHantranSecurityDefaultsAlongsideIdentityChain` và `keepsOnlyIdentityChainWithItsExistingJwtFilter`. Một test kiểm tra bean, một test kiểm tra filter thực sự được dùng.
