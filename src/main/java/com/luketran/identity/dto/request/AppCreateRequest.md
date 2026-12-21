# Bean Validation và độ dài khóa UTF-8

[Mục lục ôn phỏng vấn](../../INTERVIEW.md) · [AppCreateRequest.java](AppCreateRequest.java)

**Tình huống** — @Size(min = 64) đo được số byte HMAC sử dụng không?

## Trả lời trong 30 giây

> Với String, @Size đo độ dài theo đơn vị UTF-16. TokenServiceImpl dùng byte UTF-8. Một chuỗi 32 chữ é dựng sẵn có length 32 nhưng mã hóa thành 64 byte.

## Lần theo code

```text
JSON → DTO → @NotBlank và @Size → service → getBytes(UTF_8)
```

DTO hiện cho phép từ 32 tới 128 đơn vị chuỗi. Giới hạn cột DB và yêu cầu tối thiểu về byte là hai điều kiện riêng. Mốc 6.3.2.2 dự kiến thống nhất HS512.

## Câu hỏi đào sâu

**Đủ byte có đảm bảo khóa đủ mạnh?**

Độ dài và tính ngẫu nhiên là hai tiêu chí riêng. Khóa HMAC cần nguồn sinh phù hợp. Chuỗi lặp chỉ hữu ích làm ví dụ kiểm thử. Xem [RFC 8725 §3.5](https://www.rfc-editor.org/rfc/rfc8725#section-3.5).

## Tự kiểm tra

Viết bảng kỳ vọng cho ASCII 63, 64 byte và chuỗi Unicode. Chọn nơi kiểm tra để cả Setup lẫn Admin tạo app đều tuân thủ policy.
