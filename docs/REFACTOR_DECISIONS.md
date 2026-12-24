# Quyết định kỹ thuật cho đợt refactor Identity Service

**Trạng thái** — Đã nghiệm thu cả 7 bước trên nhánh `codex/simplify-identity-service`. Xem [mục lục ôn phỏng vấn](../src/main/java/com/luketran/identity/INTERVIEW.md).

## Nghiệm thu bước 7

- `./verify-identity.ps1` đạt 110/110 test, gồm 47 integration test HTTP trên PostgreSQL tạm với Flyway V1–V7. Không bỏ qua test nào. Đã kiểm tra rollback, hai thứ tự tranh chấp khóa khi refresh và thu hồi, cùng hai App cho một tài khoản. Mỗi cặp tài khoản và App chỉ có một phiên hoạt động.
- Lab HTTP chạy riêng với hai database tạm. Sau khi đăng ký permission `greeting.read` và cấp quyền cho tài khoản, JWT của HANTRAN_SAMPLE gọi được Sample. Force Logout đổi kết quả kiểm tra từ `false` sang `true`, refresh cũ nhận 401 `SESSION_INVALID`. Sau đăng nhập lại, JWT mới nhận `false`, JWT cũ vẫn nhận `true`.
- Dừng Identity, gọi Sample bằng JWT mới có hạn một phút được 200. Sau 125 giây, cùng JWT nhận 401 `INVALID_TOKEN` và Bearer challenge. Đây là lab riêng, không tính trong 110 test.
- Khi nâng cấp, dùng đúng baseline Flyway của Identity mới. V7 xóa bảng `account_logout`. JWT thiếu `tokenVersion` bị Identity từ chối trên hai chain bảo vệ. Client cần đọc `meta/data`, bỏ GET quản trị ForceLogout và bỏ tham chiếu `sessions[].id` trong Account Detail. Chưa xác minh các client ngoài hai repo.

## Tiến độ bước 6

- [x] 6.1.3 — Starter cung cấp HantranSecurityConfigurer cho JWT với decoder cố định.
- [x] 6.2.2 — Thêm Hantran Security cùng `hantran.version`. Giữ dependency Spring Security trực tiếp. Đây là mốc trước khi thay filter ở bài 6.3.5.
- [x] 6.3.1 — Chọn ba chain ở mức thiết kế. Public bỏ qua Bearer. Admin yêu cầu issuer IDENTITY và quyền admin. Chain cuối dùng resolver theo app được phép cho GET ForceLogout và áp dụng Default Deny.
- [x] 6.3.2.1 — Test JJWT 0.12.6 và Nimbus kiểm tra 31, 32, 47, 48, 63, 64 và 128 byte, sai thuật toán, sai khóa và sai issuer. Login qua HTTP của IDENTITY và HANTRAN_SAMPLE trên DB tạm cho HS512. `./verify-identity.ps1` đạt 51/51, gồm 26 integration test. V1–V6 đã áp dụng trên PostgreSQL tạm.
- Kiểm tra chỉ đọc trong lab thấy hai app trong DB cũ `identity` có khóa dài 128 byte UTF-8. DB đích `identity_v2` chưa tồn tại trên instance được kiểm tra lần này. Kết quả login dùng khóa thử nghiệm trên DB tạm. Không tự chạy baseline mới lên DB cũ.
- [x] 6.3.2.2 — `SigningKeyPolicy` kiểm tra tối thiểu 64 byte UTF-8 và `TokenServiceImpl` ký HS512 tường minh.
- [x] 6.3.3–6.3.4 — `AppJwtDecoderFactory` kiểm tra chữ ký, issuer, `exp` bắt buộc, `nbf` nếu có và `id` dạng UUID. Dung sai mặc định 60 giây. Resolver tra App chưa bị xóa mỗi lần xác thực, không cache manager.
- [x] 6.3.5.1–6.3.5.3 — Ba chain theo thứ tự Public, Admin, ForceLogout. Cài [Hantran Security có hai chế độ DSL](https://github.com/TranTrongHan/hantran-boot-starter/commit/82feb52de277da70e55bedabf990c63effa72275) bằng `mvn -pl hantran-boot-security -am install` từ repo Hantran trước khi build Identity với SNAPSHOT mới.
- [x] 6.3.5.4–6.3.5.5 — ForceLogout và audit dùng `CurrentUserProvider`. Auditor ưu tiên actor của transaction. Đã gỡ filter cũ và bypass, dùng handler 401/403 của Hantran.
- [x] 6.3.5.6 — `./verify-identity.ps1` đạt 93/93, gồm 34 integration test với HTTP thật và PostgreSQL tạm, Flyway V1–V6. Đã kiểm tra cả đổi khóa và soft delete trên hai chain bảo vệ.
- [x] Bước 7 — Thay cờ logout đọc một lần bằng phiên bản token của tài khoản. Kiểm tra refresh đồng thời với thu hồi và hai thiết bị trên hai App.

## Tiến độ bước 5

- [x] 5.2 — Khai báo trực tiếp Core, Data và Web với cùng `hantran.version`. Cài bản Web có `ApiResponseJacksonAutoConfiguration` độc lập để Jackson vẫn áp dụng quy tắc của Hantran khi tắt handler.
- [x] 5.3 — Tám controller dùng `ApiResponse.success`. Test HTTP kiểm tra `meta/data`, kể cả 12 trường hợp `data: null`. Setup vẫn trả 204. Auditor chỉ gắn ngữ cảnh một lần mỗi giao dịch, kể cả khi Google login chuyển từ SYSTEM sang UUID người dùng.
- [x] 5.4.1 — `AuthenticationException`, `AccessDeniedException`, `ResourceNotFoundException` và `SessionInvalidException` kế thừa `BaseException`. `IdentityErrorCode` giữ mã lỗi và hỗ trợ thông báo riêng. Khi tài khoản bị khóa, login trả 401 `AUTHENTICATION_FAILED` thay cho 429 `BRUTE_FORCE_LOCKED`. Đã bỏ `lockedUntil` khỏi response. Bộ đếm và thời hạn khóa vẫn được lưu.
- [x] 5.4.2 — Dùng GlobalExceptionHandler của Hantran Web theo cấu hình mặc định. Bỏ handler và DTO phản hồi cũ. Lỗi MVC trả `meta/data`. Validation trả danh sách field/message. Trùng thông tin đăng nhập và mật khẩu Setup quá dài trả 400 với mã riêng. Cập nhật schema OpenAPI và ví dụ trong README.
- `MethodSecurityAdvice` chạy trước handler chung và ném lại hai loại exception của Spring Security cho `ExceptionTranslationFilter`. Người dùng đã xác thực thiếu quyền nhận 403. Lỗi bất ngờ vẫn trả 500 với thông báo chung. Lỗi từ bộ lọc Security giữ `success/error` đến bước 6.

Chạy `./verify-identity.ps1` trên PostgreSQL tạm đạt 38/38 test, gồm 23 test tích hợp và 7 ca kiểm tra exception. Flyway áp dụng V1–V6. Test đăng nhập Google dùng client giả lập.

**Kết quả bước 4** — Đã cài `org.hantran:hantran-boot-data:1.0-SNAPSHOT` từ dự án Hantran. Cả 11 entity khóa UUID kế thừa `BaseEntity`. Đã bỏ `BaseJpaEntity` nội bộ. Setting giữ khóa chuỗi. Thời gian dùng `Instant` và `timestamptz`. Bảng account có `token_version` mặc định 0. Cờ account_logout vẫn hoạt động đến bước 7.

- Database mới `127.0.0.1:5432/identity_v2` dùng chung datasource cho JPA và Flyway. Khởi động JAR lần đầu áp dụng V1–V6 và Hibernate validate thành công. Lần hai không phát sinh migration. Chưa tạo App hoặc Account, Setup đang tắt. Database cũ `identity` giữ nguyên danh sách 18 bảng public và 16 dòng lịch sử EF trước và sau kiểm tra. Không tìm thấy bảng lịch sử Flyway trên database cũ.
- `IdentityAuditor` dùng ngữ cảnh của transaction đến khi Hibernate flush. Setup ghi BOOTSTRAP. Hệ thống ghi SYSTEM cho bộ đếm đăng nhập sai và Google state. Login và refresh dùng UUID chủ phiên. Thao tác quản trị lấy UUID từ principal đã xác thực của filter hiện tại. Chuyển sang `CurrentUserProvider` khi tích hợp Hantran Security ở bước 6.
- `POST /Setup/Initialize` khóa dòng duy nhất của setup_state bằng `SELECT ... FOR UPDATE` qua JdbcTemplate trong transaction JPA. Gọi ba service App, Account, AppAccess. Thành công trả 204. Mã sai, thiếu, hết hạn, tính năng tắt hoặc đã khởi tạo trả 403 với body đầu vào hợp lệ. Mật khẩu admin tối thiểu 12 ký tự và tối đa 57 byte UTF-8 để chừa 15 byte cho secret trước khi BCrypt xử lý. Xem [hướng dẫn khởi tạo](../README.md#first-administrator).
- Đã thống nhất tạm khóa POST và PUT công khai của `/Identity/ResetPassword` vì luồng cũ trả thẳng mã reset. Gỡ mapping khỏi controller và chặn trong SecurityConfig. Giữ `PUT /Admin/Account/{id}/Password`. Chỉ mở lại reset công khai khi có xác minh quyền sở hữu email.
- `verify-identity.ps1` đạt 23/23 test, gồm 15 test tích hợp. Kiểm tra bổ sung trong BeforeAll gồm rollback khi lỗi cấp quyền, hai request đồng thời, đăng nhập ngay và OpenAPI. JAR trên PostgreSQL tạm trả 403 khi hết hạn, 204 khi hợp lệ rồi 403 sau restart. Chưa thử trao đổi mã Google. Chỉ sử dụng cục bộ cho đến khi hoàn thành kiểm tra issuer quản trị ở bước 6.

**Kết quả bước 3** — Mỗi bảng có một entity và một Spring Data repository. Đã bỏ các package `entity.jpa`, `repository.jpa`, `repository.adapter`, `mapper` và dependency MapStruct. `Setting` giữ khóa chuỗi. Các bảng có xóa mềm vẫn dùng `BaseJpaEntity` nội bộ cho đến bước 4.

- Truy vấn chi tiết tài khoản tải riêng thông tin xác thực, quyền truy cập và phiên trong transaction chỉ đọc. `@EntityGraph` tải các quan hệ cần cho DTO. Tra cứu AppAccess dùng DTO để giữ JSON cũ và tránh lộ bí mật.
- Hibernate sinh UUID khi thêm mới. Gán lại permission cho role ghi thao tác xóa trước khi thêm lại cặp khóa. Setup permission dùng ID để cập nhật trong app hiện tại. ID lạ trả 404 và rollback, bỏ trống ID để tạo mới.
- `verify-identity.ps1` đạt 18/18 test, gồm 12 test HTTP trên PostgreSQL tạm với V1–V7. Năm test mới kiểm tra chi tiết tài khoản, vòng đời Account/AppAccess và Force Logout, role và permission, đặt lại mật khẩu một lần và lưu Google OAuth state. Chưa thử trao đổi mã với Google.
- Cần xử lý trước khi triển khai thực tế. Luồng reset hiện trả ID trực tiếp cho người gọi công khai và chấp nhận ID đó để đổi mật khẩu. Bước 3 giữ hành vi cũ. Cần chuyển sang xác minh quyền sở hữu email và gửi mã qua kênh riêng.

**Kết quả bước 2** — Đã chuyển toàn bộ package và test sang cấu trúc phân tầng. `IdentityApplication` ở package gốc dùng cơ chế quét mặc định của Spring Boot. Riêng App đã dùng chung một entity và một Spring Data repository. Các nghiệp vụ khác tạm giữ `entity.jpa`, `repository.jpa`, `repository.adapter` và `mapper`. App còn kế thừa `BaseJpaEntity` của Identity cho đến khi chuyển schema và tích hợp Hantran Data ở bước 4.

`verify-identity.ps1` đạt 13/13 test, gồm 7 test HTTP. CRUD App kiểm tra cả dấu xóa mềm trong PostgreSQL và việc loại các trường bí mật khỏi danh sách trả về. JAR chạy độc lập trên PostgreSQL tạm, áp dụng V1–V7 và trả về OpenAPI với login cùng bốn thao tác quản trị App.

**Kết quả bước 1** — Gộp thành một POM và giữ nguyên nội dung 162 file nguồn, tài nguyên và test. `verify-identity.ps1` đạt 13/13 test, gồm 7 test HTTP. Chạy trực tiếp JAR trên PostgreSQL tạm đã áp dụng V1–V7 và trả về OpenAPI có `POST /Identity/Login/Password`. Database mới cho baseline ở bước 4 chưa được tạo.

Mục tiêu là giảm số lớp phải sửa khi thêm nghiệp vụ, dùng lại các thành phần chung của Hantran và vận hành Identity như dịch vụ xác thực tập trung cho nhiều ứng dụng. Các mục 1–5 ghi lại hành vi đã thống nhất. Cây thư mục, tên migration và cách chia commit là đề xuất triển khai. Mục 6–7 mô tả thứ tự thực hiện và cách nghiệm thu.

## 1. Phạm vi và kiến trúc

- Refactor repo Git chính `D:\Microservices\identity-service`, giữ lịch sử Git. Giữ nguyên project thử nghiệm `single-module/identity-service`.
- Mốc đối chiếu là commit `57e9315`, Java 21, Spring Boot 4.0.9 và PostgreSQL. Lần chạy `verify-identity.ps1` tại mốc này đạt 13/13 test, gồm 7 test HTTP.
- Gộp `domain`, `application`, `infrastructure` và `webapi` thành một module Maven, một `pom.xml` ở gốc và một JAR chạy được.
- Tổ chức package theo tầng theo [bài viết của Kamlesh Patil](https://dev.to/kamlesh_patil/spring-boot-project-structure-best-practices-used-in-production-4h85). Hantran vẫn là thư viện multi-module độc lập. Identity sử dụng các artifact qua Maven dependency.

### Cấu trúc đích

```text
identity-service/
├── pom.xml
├── verify-identity.ps1
├── docs/
└── src/
    ├── main/
    │   ├── java/com/luketran/identity/
    │   │   ├── IdentityApplication.java
    │   │   ├── controller/admin/AdminAppController.java
    │   │   ├── controller/common/IdentityController.java
    │   │   ├── controller/SetupController.java
    │   │   ├── service/AppService.java
    │   │   ├── service/impl/AppServiceImpl.java
    │   │   ├── repository/AppRepository.java
    │   │   ├── entity/App.java
    │   │   ├── dto/request/AppUpdateRequest.java
    │   │   ├── dto/response/AppDataResponse.java
    │   │   ├── config/
    │   │   ├── security/
    │   │   └── exception/
    │   └── resources/db/migration/
    └── test/java/com/luketran/identity/
```

Đặt lớp `@SpringBootApplication` ở package gốc để Spring tìm thấy các component, entity và repository bên dưới. Phân tầng bằng package giúp giữ luồng xử lý dễ theo dõi khi bỏ ranh giới biên dịch giữa bốn module. Khi review, kiểm tra controller chỉ gọi service và không truy cập trực tiếp repository.

Ví dụ luồng cập nhật App đi từ Controller qua Service đến Spring Data JPA.

| Thành phần | Trách nhiệm |
| --- | --- |
| `controller.admin.AdminAppController` | Nhận request, kiểm tra đầu vào, trả response |
| `service.AppService`, `service.impl.AppServiceImpl` | Định nghĩa nghiệp vụ, thực thi và quản lý transaction |
| `repository.AppRepository`, `entity.App` | Truy vấn và ánh xạ dữ liệu, giữ quy tắc xóa mềm |
| `dto.request`, `dto.response` | Tách hợp đồng HTTP khỏi entity, tránh lộ khóa ký |

Hợp nhất Domain Entity và JPA Entity khi chúng biểu diễn cùng dữ liệu. Bỏ adapter và mapper dư thừa sau khi chuyển hết nơi sử dụng. Giữ mapping DTO khi cần. Đặt cấu hình, bảo mật và lỗi riêng của Identity trong `config`, `security` và `exception`.

## 2. Tích hợp Hantran và thiết kế lại database

Tích hợp cả bốn module trong cùng đợt refactor.

| Artifact | Cách áp dụng |
| --- | --- |
| `hantran-boot-data` | Dùng `BaseEntity`, JPA auditing và `markDeleted` cho entity phù hợp. Repository lọc bản ghi còn hiệu lực. Giữ khóa chuỗi của Setting. |
| `hantran-boot-core` | Dùng `ApiResponse` với `meta/data`. Chưa có client nên bỏ wrapper cũ trực tiếp. |
| `hantran-boot-starter-web` | Dùng xử lý lỗi MVC chung cho validation và nghiệp vụ. Kiểm tra auditing vì Web kéo theo Data và Core. |
| `hantran-boot-security` | Dùng Resource Server và handler 401/403 chung. Identity vẫn phụ trách đăng nhập, cấp và làm mới token. |

**Thiết kế lại schema từ đầu** với baseline Flyway mới. Bao gồm quan hệ, ràng buộc, index, trường audit, `tokenVersion` và trạng thái khởi tạo. Không seed tài khoản root, mật khẩu hay khóa ký cố định trong SQL.

### PostgreSQL và Flyway

**Tạo database PostgreSQL mới, giữ nguyên database cũ.** Khi triển khai, cấu hình JDBC URL riêng cho Identity và kiểm tra đích của cả ứng dụng lẫn Flyway trước khi chạy migration. Giữ V1–V7 trong lịch sử Git. Khi chuyển baseline, chỉ đóng gói bộ migration mới trong JAR. Không chạy `clean`, `repair` hay migration mới trên database cũ. Không chuyển tài khoản, khóa ký hoặc phiên cũ trong đợt này.

Đề xuất chia migration theo quan hệ phụ thuộc. Tạo bảng được tham chiếu trước hoặc thêm khóa ngoại sau khi cả hai bảng đã tồn tại.

| Migration dự kiến | Nội dung |
| --- | --- |
| `V1__create_identity_tables.sql` | Account, thông tin đăng nhập, tokenVersion |
| `V2__create_application_tables.sql` | App, mã ứng dụng duy nhất và cấu hình ký token |
| `V3__create_authorization_tables.sql` | AppAccess, role, permission và ràng buộc liên kết |
| `V4__create_session_tables.sql` | Phiên theo tài khoản và app, hạn phiên, yêu cầu đặt lại mật khẩu |
| `V5__create_setup_and_settings_tables.sql` | Setting và một bản ghi trạng thái Setup chưa hoàn tất để khóa khi khởi tạo |
| `V6__create_indexes.sql` | Index phục vụ tra cứu quyền, phiên và thu hồi theo tài khoản, tránh trùng index của ràng buộc duy nhất |
| `V7__drop_account_logout.sql` | Xóa bảng cờ cũ sau khi chuyển sang `account.token_version` |

Đề xuất dùng `Instant` và PostgreSQL `TIMESTAMPTZ` cho thời điểm audit và hạn phiên. Flyway quản lý DDL, Hibernate chạy `validate`. Nếu cần quay lại phiên bản cũ, dùng bản build cũ cùng cấu hình database cũ. Dữ liệu phát sinh trên database mới không tự đồng bộ về bản cũ.

### Auditing

Kế thừa `BaseEntity` của Hantran cho entity phù hợp để dùng chung UUID, thời điểm tạo, cập nhật và xóa mềm. Identity cung cấp một bean `AuditorAware<String>` để xác định người thực hiện. Bean mặc định của Hantran dùng `@ConditionalOnMissingBean` nên sẽ nhường chỗ. Tái sử dụng `CurrentUserProvider` và listener của Hantran.

| Ngữ cảnh ghi dữ liệu | Giá trị cho createdBy khi tạo và updatedBy khi cập nhật |
| --- | --- |
| Request có JWT đã xác thực | UUID dạng chuỗi của người thực hiện, lấy từ claim `id`, kể cả khi admin sửa tài khoản khác |
| Login hoặc refresh thành công | UUID của tài khoản vừa xác thực bằng thông tin đăng nhập hoặc phiên hợp lệ |
| Tạo App, Account và AppAccess đầu tiên | `BOOTSTRAP` |
| Tác vụ tự động của hệ thống | `SYSTEM` |

Giữ ngữ cảnh audit đến khi JPA flush và dọn sau giao dịch. Không dùng `SYSTEM` làm giá trị mặc định cho mọi request ẩn danh. Khi cập nhật, giữ nguyên `createdBy`.

## 3. Quản trị viên đầu tiên

`POST /Setup/Initialize` gọi ba service trong một transaction để tạo app `IDENTITY`, tạo tài khoản có thông tin đăng nhập và cấp `AppAccess` với scope `admin`. Nếu một bước lỗi, rollback toàn bộ. Sau khi thành công, khóa endpoint và cho phép admin đăng nhập ngay. Các endpoint tạo dữ liệu thông thường dưới `/Admin/**` luôn yêu cầu quyền quản trị.

### Bảo vệ Setup

1. Mặc định tắt. Đề xuất dùng `IDENTITY_SETUP_ENABLED`, `IDENTITY_SETUP_SECRET` và `IDENTITY_SETUP_EXPIRES_AT`. Chỉ mở khi bật rõ ràng, có mã bí mật và thời hạn hợp lệ. Thiếu cấu hình hoặc quá hạn thì từ chối.
2. Nhận mã qua header `X-Setup-Secret`. Body chứa `username`, `password` và `email` của admin đầu tiên. Không ghi mã, mật khẩu hay khóa ký vào log hoặc response.
3. Trong giao dịch, khóa bản ghi trạng thái Setup rồi kiểm tra lại trạng thái. Tạo app với khóa ký tự sinh, tài khoản và quyền. Ghi trạng thái hoàn tất trong cùng giao dịch. Một request duy nhất có thể thành công. Khi rollback, có thể thử lại nếu mã còn hạn.
4. Lưu trạng thái bền vững để restart hoặc xóa admin cũng không mở lại Setup. Ứng dụng phải khởi động được khi chưa có khóa ký và nhận khóa mới ngay sau khi commit.
5. **Luôn ẩn endpoint khỏi Swagger UI và OpenAPI** bằng `@Hidden` trên phương thức khởi tạo. Kiểm tra secret, thời hạn và trạng thái với mọi lời gọi trực tiếp, kể cả khi Swagger bị tắt.

## 4. Xác thực tập trung cho nhiều ứng dụng

Mỗi app có khóa ký riêng. Xác minh chữ ký, issuer và hạn token theo app đã đăng ký. Bỏ ngoại lệ `bypassUserIds`.

| Endpoint | Chính sách |
| --- | --- |
| `POST /Identity/Login/Password` | Xác thực thông tin đăng nhập và quyền truy cập app. |
| `POST /Identity/RefreshToken` | Kiểm tra refresh token, phiên còn hiệu lực, tài khoản và app tương ứng. |
| `POST /Setup/Initialize` | Kiểm tra riêng theo mục 3. |
| `/Admin/**`, `/AppPermission/All`, `/AppRole/All` | Yêu cầu `iss=IDENTITY` và quyền `admin`. Thiếu token, sai issuer, sai chữ ký hoặc hết hạn trả 401. Thiếu quyền trả 403. Giữ Bearer challenge và JSON chung. |
| `/Identity/ForceLogout` | App được phép dùng JWT hợp lệ để kiểm tra trạng thái của chính tài khoản trong token. |

**Bỏ qua Bearer trên endpoint công khai**, kể cả khi access token đã hết hạn. Identity dùng `SecurityFilterChain` riêng không bật xử lý Bearer, khớp chính xác HTTP method và đường dẫn. Chỉ đặt `permitAll()` vẫn có thể khiến bộ lọc xác thực xử lý Bearer trước khi xét quyền. Không dùng Bearer đi kèm để xác định tài khoản hoặc người ghi audit cho refresh.

Public chỉ mở các POST đăng nhập, Google, refresh và Setup cùng các GET Swagger, API docs và health đã khai báo. Reset mật khẩu công khai vẫn bị khóa. Admin tra khóa của IDENTITY khi có Bearer để cho phép khởi động với database trống. Chain cuối chỉ cho phép `GET /Identity/ForceLogout` sau xác thực và từ chối các đường dẫn còn lại.

## 5. Force Logout trên mọi ứng dụng và thiết bị

- Dùng Token Versioning thay cờ logout đọc một lần. Login và refresh đưa phiên bản của tài khoản vào JWT. Không đưa ID session vào JWT vì ID này đang là refresh token.
- Khi admin buộc đăng xuất, tăng `tokenVersion` và thu hồi mọi session của tài khoản trong cùng transaction. Refresh token cũ mất hiệu lực ngay.
- Mọi phiên cũ có JWT còn hạn đều nhận `true` khi kiểm tra ForceLogout, kể cả khi thiết bị khác đã kiểm tra hoặc đăng nhập lại. Phiên mới nhận `false`.
- Phương án A dùng access token ngắn hạn. Sample xác minh JWT cục bộ nên JWT cũ có thể dùng tới khi hết hạn cộng clock skew. Client gọi GET để biết cần đăng xuất. Nếu client bỏ qua bước này, Sample vẫn có thể trả 200. Chưa dùng Redis hoặc introspection.
- Refresh và PUT quản trị cùng khóa hàng Account bằng `PESSIMISTIC_WRITE`. Refresh đọc lại phiên sau khi lấy khóa. Mỗi PUT thành công đều tăng phiên bản, kể cả khi không còn phiên.

## 6. Lộ trình triển khai đề xuất

Mỗi giai đoạn có một commit riêng sau khi kiểm chứng. Chạy `.\verify-identity.ps1` với PostgreSQL tạm sau từng giai đoạn. Giữ hành vi cũ trong ba bước đầu để tách lỗi di chuyển code khỏi thay đổi nghiệp vụ.

| Bước | Thay đổi | Điều kiện chuyển bước |
| --- | --- | --- |
| 1. Gộp Maven | Chuyển source, test, resources về `src`, giữ package hiện tại. Hợp nhất dependency, annotation processor, plugin Spring Boot và Flyway. Sửa đường dẫn Surefire trong script. | Build từ root ra một JAR chạy được. Đối chiếu 13 test với V1–V7 trên PostgreSQL tạm. |
| 2. Chuyển App làm mẫu | Đưa lớp khởi động về package gốc. Chuyển controller, service và repository. Hợp nhất App với AppJpaEntity, bỏ adapter dư thừa. | CRUD và xóa mềm đúng, DTO không lộ khóa ký. |
| 3. Chuyển các nghiệp vụ còn lại | Chuyển Account, AppAccess, Role, Permission, Session và Setting theo từng nhóm. Sửa import, JPQL, mapper và test trước khi bỏ lớp cũ. | Không còn tham chiếu module cũ. Login, refresh, phân quyền và các luồng hiện có vẫn hoạt động. |
| 4. Hantran Data và database mới | Chuyển entity, auditing, truy vấn, baseline Flyway và transaction Setup cùng nhau. Chuẩn bị tokenVersion và bảo vệ Setup ngay khi thêm endpoint. | Database trống khởi động được, Hibernate validate thành công, tạo admin một lần và đăng nhập ngay. |
| 5. Hantran Core và Web | Thay wrapper cũ bằng meta/data, dùng xử lý lỗi chung. Cập nhật OpenAPI, ví dụ và test HTTP. | Kiểm tra response thành công, validation, lỗi nghiệp vụ và chỉ một bean auditor hoạt động. |
| 6. Hantran Security | Tách chain công khai và bảo vệ, cấu hình xác minh theo app, dùng handler chung. Bỏ bypass và filter JWT cũ khi đã chuyển hết. | Hoàn tất kiểm thử issuer, quyền, Bearer hết hạn, audit qua CurrentUserProvider và các trường hợp 401/403. |
| 7. Force Logout | Tăng tokenVersion và thu hồi phiên đồng thời. Thay cờ đọc một lần, đồng bộ giao dịch refresh với thu hồi. | Mọi phiên cũ bị chặn refresh. Kiểm chứng hai app, hai thiết bị và Sample API. |

## 7. Checklist nghiệm thu

- [x] Chạy `.\verify-identity.ps1` và đối chiếu báo cáo Surefire. Giữ độ bao phủ 13 test gốc, bổ sung test mới và sửa kỳ vọng cho các hành vi đã thay đổi.
- [x] Khởi động JAR trên database mới trống, chạy lại lần hai không sinh dữ liệu trùng. Xác nhận database cũ và lịch sử Flyway cũ nguyên trạng.
- [x] Kiểm tra người tạo, người cập nhật, `BOOTSTRAP`, `SYSTEM`, login và refresh sau khi flush. Thao tác kế tiếp không nhận nhầm auditor của giao dịch trước.
- [x] Setup từ chối khi tắt, thiếu mã, sai mã hoặc hết hạn. Hai request đồng thời chỉ một thành công. Lỗi khi cấp quyền phải rollback cả App và Account. Kiểm tra tự khóa sau restart và sau khi xóa admin.
- [x] Không có `/Setup/Initialize` trong `paths` của `/v3/api-docs` và Swagger UI kể cả khi bật Setup trước lần khởi tạo đầu tiên.
- [x] Kiểm tra JSON `meta/data` cho thành công và lỗi MVC 400, 401, 403, 404, 500.
- [x] Kiểm tra JSON `meta/data` cho 401, 403 từ Spring Security và Bearer challenge ở các API được bảo vệ.
- [x] Cả ba nhóm quản trị từ chối token HANTRAN_SAMPLE có scope admin với 401. Đã kiểm tra thiếu token, sai chữ ký, hết hạn vượt dung sai và thiếu quyền trên `/Admin/App/All`.
- [x] Lặp lại đầy đủ các ca lỗi trên hai endpoint `/AppPermission/All` và `/AppRole/All`.
- [x] Login và refresh thành công với thông tin hợp lệ dù Bearer hết hạn. Refresh ghi audit theo chủ phiên.
- [x] Kiểm tra phiên bị thu hồi khi Bearer còn hạn và xác nhận Bearer không thay thế mật khẩu hay mã Setup.
- [x] Dùng hai app trên hai thiết bị của cùng tài khoản. Sau Force Logout, cả hai refresh token cũ bị từ chối. Thiết bị A nhận `true` rồi đăng nhập lại và nhận `false` với JWT mới. Thiết bị B dùng JWT cũ còn hạn vẫn nhận `true`.
- [x] Lặp lại Force Logout, kiểm tra tài khoản khác không bị ảnh hưởng. Khi refresh chạy đồng thời với thu hồi, phiên cũ không nhận được token mang phiên bản mới.
- [x] Khi Identity dừng, Sample API vẫn xác minh cục bộ được JWT hợp lệ còn hạn và từ chối JWT hết hạn. Ghi rõ giới hạn thu hồi ở mục 5 trong hướng dẫn tích hợp.
