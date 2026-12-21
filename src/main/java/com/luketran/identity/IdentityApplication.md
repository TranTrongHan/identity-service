# Spring Boot, DI và kiến trúc một JAR

[Mục lục ôn phỏng vấn](INTERVIEW.md) · [IdentityApplication.java](IdentityApplication.java)

**Tình huống** — Ai tạo đối tượng mà controller nhận qua constructor?

## Trả lời trong 30 giây

> IdentityApplication nằm ở package gốc. Spring Boot khởi tạo ApplicationContext, quét các component ở package con và dùng constructor để đưa implementation vào controller. Repository JPA được Spring Data tạo proxy.

## Lần theo code

```text
Controller → service → repository → PostgreSQL
```

Cấu trúc package phân tách trách nhiệm trong cùng JAR. `@RequiredArgsConstructor` sinh constructor cho các field final cần khởi tạo. Bean từ Hantran được đưa vào qua auto-configuration.

## Câu hỏi đào sâu

**Nếu tự new một service có @Transactional thì sao?**

Lời gọi trực tiếp vào instance tự tạo không đi qua transaction proxy của Spring. Unit test thuần Java phù hợp kiểm tra tính toán, còn rollback nên kiểm chứng trong Spring context.

## Tự kiểm tra

Chọn `SetupService`, liệt kê dependency của constructor rồi chỉ ra lệnh nào phải nằm trong cùng transaction.
