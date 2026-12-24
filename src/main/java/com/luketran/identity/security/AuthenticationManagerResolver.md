# Multi-tenancy và ba SecurityFilterChain

[Mục lục ôn phỏng vấn](../INTERVIEW.md) · [AppAuthenticationManagerResolver.java](AppAuthenticationManagerResolver.java)

**Tình huống** — Một JWT của Sample có thể dùng trên ForceLogout nhưng bị từ chối ở Admin vì sao?

## Trả lời trong 30 giây

> Phương án A chọn chain theo endpoint. Public bỏ qua Bearer, Admin dùng decoder cố định cho IDENTITY, chain cuối dùng resolver chọn manager theo issuer được phép cho ForceLogout. Các URL còn lại phải bị từ chối.

## Lần theo code

```text
FilterChainProxy → chọn chain → resolve(request) → authenticate(token)
Manager trung gian → resolve(issuer) → manager của app → JWT validator
```

Identity dùng `JwtIssuerAuthenticationManagerResolver` để chuyển từ HTTP request sang issuer. App code và khóa HMAC trong PostgreSQL cần nguồn manager riêng. Factory discovery theo issuer URL không khớp mô hình này. Xem [Spring Security Multi-tenancy](https://docs.spring.io/spring-security/reference/7.0/servlet/oauth2/resource-server/multitenancy.html).

## Câu hỏi đào sâu

**Tại sao @Qualifier chưa đủ?**

Qualifier chọn bean khi inject. Resolver cho phép chọn khi xử lý request. Cache manager cần chính sách làm mới khi app đổi khóa hoặc bị xóa.

## Tự kiểm tra

Vẽ lại hai đường đi của cùng một token. Nếu Admin từ chối ở chain thứ hai, Spring không thử chain tiếp theo. Giải thích vì sao chain cuối phải bao phủ URL chưa khai báo.
