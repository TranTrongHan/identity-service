# Ôn phỏng vấn — Identity Service

Đọc câu hỏi trước, tự trả lời trong 30 giây rồi mở bài để đối chiếu code và luyện câu hỏi đào sâu.

1. [Spring Boot, DI và kiến trúc một JAR](IdentityApplication.md) — Ai tạo đối tượng mà controller nhận qua constructor?
2. [ConfigurationProperties và điều kiện mở Setup](config/SetupProperties.md) — Điều gì xảy ra khi thiếu thời hạn khởi tạo?
3. [Transaction, khóa dòng và khởi tạo admin](service/SetupService.md) — Hai instance nhận yêu cầu tạo admin đầu tiên cùng lúc thì sao?
4. [Đăng nhập và noRollbackFor](service/impl/PasswordLogin.md) — Nếu đăng nhập sai ném RuntimeException, làm sao bộ đếm vẫn tăng?
5. [BCrypt, salt và giới hạn byte](helper/PasswordHelper.md) — Vì sao hai lần encode cùng mật khẩu cho hai chuỗi khác nhau?
6. [Refresh token và vòng đời phiên](service/impl/RefreshToken.md) — Tại sao API xác thực JWT mà vẫn có bảng account_session?
7. [Force Logout và giới hạn thu hồi JWT](service/impl/ForceLogout.md) — Xóa refresh session có vô hiệu hóa JWT đã phát hành ngay không?
8. [RBAC, scope và quyền hiệu lực](helper/ScopeHelper.md) — Role cho phép đọc và ghi nhưng account bị trừ quyền ghi thì JWT chứa gì?
9. [Account, app và ranh giới quyền](entity/AppAccess.md) — An là admin của app A thì có quyền tương tự ở app B không?
10. [Google OAuth và ranh giới kiểm thử](client/GoogleOAuthClientImpl.md) — Login Google thành công trong integration test chứng minh điều gì?
11. [AuditorAware và vòng đời transaction](config/IdentityAuditor.md) — Lúc login chưa có Bearer token, ai điền createdBy?
12. [SecurityFilterChain, Stateless và CSRF](config/SecurityConfig.md) — Vì sao có account_session trong DB dù cấu hình STATELESS?
13. [Auto-configuration và back-off theo bean](config/AutoConfiguration.md) — Vì sao đã thêm Hantran Security mà lỗi 401 vẫn dùng JSON cũ?
14. [Xác thực Bearer và lựa chọn issuer](security/JwtAuthenticationFilter.md) — Có được đọc iss trước khi kiểm tra chữ ký không?
15. [Multi-tenancy và ba SecurityFilterChain](security/AuthenticationManagerResolver.md) — Một JWT của Sample có thể dùng trên ForceLogout nhưng bị từ chối ở Admin vì sao?
16. [JJWT, Nimbus và chính sách thuật toán](service/impl/TokenServiceImpl.md) — Comment ghi HS256 nhưng token tích hợp lại là HS512. Tin vào đâu?
17. [Bean Validation và độ dài khóa UTF-8](dto/request/AppCreateRequest.md) — @Size(min = 64) đo được số byte HMAC sử dụng không?
18. [Method security và thứ tự ControllerAdvice](security/MethodSecurityAdvice.md) — Tại sao từ chối quyền ở @PreAuthorize có thể bị trả thành 500?
19. [Business exception và hợp đồng lỗi MVC](exception/IdentityErrorCode.md) — Một API trả 401 khi sai mật khẩu, API khác trả 401 khi thiếu JWT. JSON có giống nhau chưa?
20. [Mapped superclass, UUID và Instant](entity/BaseEntity.md) — Vì sao Account kế thừa BaseEntity còn Setting thì không?
21. [Dirty checking và soft delete](repository/SoftDelete.md) — Tại sao xóa app chỉ gọi markDeleted mà không thấy DELETE?
22. [AttributeConverter và enum lưu trong DB](converter/AuthFieldTypeConverter.md) — Nếu đổi thứ tự enum thì dữ liệu cũ có bị đọc sai không?
23. [Pagination và DTO ở biên HTTP](dto/request/Pagination.md) — Trang 3 với size 10 bắt đầu từ dòng nào?
24. [Flyway, Hibernate validate và partial index](repository/Flyway.md) — Vì sao dùng cả migration lẫn ddl-auto validate?
25. [Integration test với PostgreSQL tạm](RegressionTesting.md) — Vì sao mvn test xanh chưa đủ để xác nhận luồng login?
