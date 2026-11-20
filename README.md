<div align="center">

# 🎓 University Course Registration System (Event-Driven Microservices)
### Hệ Thống Đăng Ký Tín Chỉ Chịu Tải Cao Theo Kiến Trúc Hướng Sự Kiện

[![Java](https://img.shields.io/badge/Java-21-orange.svg?style=for-the-badge&logo=openjdk)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.1.2-green.svg?style=for-the-badge&logo=springboot)](https://spring.io/projects/spring-boot)
[![Spring Cloud](https://img.shields.io/badge/Spring_Cloud-2025.1.0-blue.svg?style=for-the-badge&logo=spring)](https://spring.io/projects/spring-cloud)
[![React](https://img.shields.io/badge/React-18/19-61DAFB.svg?style=for-the-badge&logo=react)](https://react.dev/)
[![TypeScript](https://img.shields.io/badge/TypeScript-5.x-3178C6.svg?style=for-the-badge&logo=typescript)](https://www.typescriptlang.org/)
[![TiDB Cloud](https://img.shields.io/badge/TiDB_Cloud-Serverless-brightgreen.svg?style=for-the-badge&logo=pingcap)](https://tidbcloud.com/)
[![Apache Kafka](https://img.shields.io/badge/Apache_Kafka-KRaft_Mode-black.svg?style=for-the-badge&logo=apachekafka)](https://kafka.apache.org/)
[![Redis](https://img.shields.io/badge/Redis-7.x-red.svg?style=for-the-badge&logo=redis)](https://redis.io/)

<p align="center">
  <b>Giải quyết triệt để bài toán nghẽn mạng & sập hệ thống mỗi mùa đăng ký tín chỉ đại học với mô hình Flash-Sale e-Commerce, Transactional Outbox Pattern và Event-Driven Architecture.</b>
</p>

</div>

---

## 📌 1. Bối cảnh & Đặt vấn đề

Tại hầu hết các trường Đại học, cổng thông tin đào tạo thường xuyên rơi vào tình trạng **quá tải, nghẽn mạng hoặc sập server** ngay khi vừa mở cổng đăng ký học phần:
- Hàng ngàn đến hàng chục ngàn sinh viên cùng tranh chấp số lượng chỉ tiêu có hạn của các lớp học phần hot.
- **Race Condition & Over-enrollment:** Nhiều giao dịch tranh chấp đồng thời dẫn đến tình trạng số sinh viên đăng ký vượt quá sĩ số tối đa (`available_seats < 0`).
- **Database Lock Contention:** Các truy vấn `SELECT FOR UPDATE` gây thắt cổ chai (bottleneck) và dẫn đến Deadlock trên cơ sở dữ liệu quan hệ truyền thống.
- **Double-click & Spam Requests:** Hành vi spam F5 và click liên tục từ người dùng làm kiệt quệ tài nguyên máy chủ.

### 💡 Giải pháp công nghệ
Dự án áp dụng mô hình xử lý bất đồng bộ chịu tải cao tương tự các hệ thống **Flash Sale e-Commerce**:
- **Load Leveling (Giảm xóc tải):** Tách luồng tiếp nhận (Intake API) và luồng xử lý ghi danh (Seat Allocation Consumer). Request được đẩy vào hàng đợi **Apache Kafka** để xử lý tuần tự theo từng lớp học phần.
- **Phân hoạch theo Lớp học phần (Keyed Kafka Partitioning):** Tin nhắn được định tuyến theo `classSectionId`, đảm bảo các thao tác trên cùng một lớp học phần luôn được xử lý tuần tự chính xác 100%, loại bỏ hoàn toàn nguy cơ tranh chấp sĩ số.
- **Chống Spam & Double-click:** Ứng dụng cơ chế **Idempotency** với Redis Distributed Lock (`SET NX`) ngăn chặn triệt để hành vi gửi lặp yêu cầu.
- **Phản hồi thời gian thực (Real-time Feedback):** Bắn thông báo kết quả ghi danh trực tiếp về giao diện người dùng thông qua giao thức **WebSocket (STOMP)**.

---

## 🏗️ 2. Kiến trúc Hệ thống (System Architecture)

Hệ thống được thiết kế theo mô hình **Database-per-Service Microservices** kết hợp **Transactional Outbox Pattern**:

```mermaid
flowchart TD
    Client["💻 Client (React + TypeScript SPA)"] -->|HTTP / REST| Gateway["🚪 API Gateway (Port 8080)\nSpring Cloud Gateway + JWT Filter"]
    Client <-->|WebSocket STOMP| EnrollWs["🔔 Real-time Notification"]

    Gateway -->|Forward: /api/auth/**| AuthSvc["🔐 Auth Service (Port 8083)\nUser, RBAC, Anti-Brute-Force"]
    Gateway -->|Forward: /api/courses/**| CourseSvc["📚 Course Service (Port 8081)\nSource of Truth: Học phần, Lịch học"]
    Gateway -->|Forward: /api/enrollments/**| EnrollSvc["⚡ Enrollment Service (Port 8082)\nIntake API & Dispute Resolver"]

    AuthSvc <-->|Cache Token State & Session| Redis[("🔴 Redis Cache & Lock")]
    EnrollSvc <-->|Rate Limit & Lock SET NX| Redis

    AuthSvc -->|TLS/SSL| AuthDB[("🗄️ auth_db (TiDB Cloud)")]
    CourseSvc -->|TLS/SSL| CourseDB[("🗄️ course_db (TiDB Cloud)")]
    EnrollSvc -->|TLS/SSL| EnrollDB[("🗄️ enrollment_db (TiDB Cloud)")]

    CourseSvc -.->|Outbox Poller: course.section.events| Kafka{{"📬 Apache Kafka"}}
    EnrollSvc -.->|Intake: enrollment.commands| Kafka
    Kafka -.->|Consumer Replicate| EnrollSvc
    Kafka -.->|Seat Allocation Consumer| EnrollSvc
```

---

## 🧩 3. Chi tiết các Phân hệ & Cổng dịch vụ

### 🌐 Phân hệ Frontend (React SPA)
- **Công nghệ:** React 18/19, TypeScript, Vite, Tailwind CSS, TanStack Query (React Query), Axios, Lucide Icons.
- **Tính năng chính:**
  - Cổng đăng nhập sinh viên & quản trị viên (Admin).
  - Bảng tra cứu học phần mở theo học kỳ, bộ lọc linh hoạt (môn học, khoa, thời khóa biểu).
  - Giao diện thời khóa biểu trực quan (Weekly Timetable View) cảnh báo trùng lịch tức thì.
  - Cổng đăng ký tín chỉ một chạm (One-click Enrollment) với trạng thái xử lý trực quan (Pending ➔ Success / Failed).
  - Kênh kết nối WebSocket STOMP lắng nghe thông báo kết quả ghi danh thời gian thực.
  - Phân hệ quản trị (Admin Dashboard): Quản lý tài khoản, cấu hình sĩ số lớp, xem lịch sử thay đổi (Audit Log).

---

### ⚙️ Phân hệ Backend Microservices (Spring Boot 4.1.2)

| Service | Port | Database | Trách nhiệm chính |
| :--- | :---: | :---: | :--- |
| **`api-gateway`** | `8080` | *Không* | Điểm đón request tập trung, xác thực chữ ký JWT, rate-limiting, inject danh tính (`X-User-Id`, `X-Student-Id`, `X-User-Role`) xuống microservices. |
| **`auth-service`** | `8083` | `auth_db` | Xác thực đăng nhập, mã hóa BCrypt, chống Brute-Force (tạm khóa tài khoản sau $N$ lần sai), cấp/thu hồi JWT & Refresh Token SHA-256, đồng bộ trạng thái tài khoản lên Redis. |
| **`course-service`** | `8081` | `course_db` | **Source of Truth** quản lý danh mục: Học kỳ, Môn học, Môn tiên quyết, Lớp học phần, Lịch học. Áp dụng Transactional Outbox Pattern đồng bộ trạng thái lớp sang Kafka. |
| **`enrollment-service`** | `8082` | `enrollment_db` | **Intake API:** Tiếp nhận lệnh đăng ký/hủy, kiểm tra cờ Redis, phát sinh `requestId` và bắn sự kiện vào Kafka.<br>**Allocation Consumer:** Tranh chấp chỉ tiêu ghế nguyên tử (Atomic Seat Allocation), xử lý tranh chấp, ghi kết quả và bắn WebSocket. |
| **`common-library`** | *Library* | *Không* | Thư viện nội bộ chứa DTO chuẩn, `ApiResponse<T>`, `ErrorCode`, `AppException` và các Event Contracts Kafka dùng chung. |

---

## 🛠️ 4. Công nghệ & Hạ tầng sử dụng (Tech Stack)

### Backend
- **Core:** Java 21 LTS, Spring Boot `4.1.2`, Spring Cloud `2025.1.0`.
- **Bảo mật & Xác thực:** Spring Security, `jjwt` 0.12.6, SHA-256 token hashing.
- **ORM & Data Access:** Spring Data JPA, Hibernate `7.4.13.Final`, MySQL Connector/J.
- **Validation & Tools:** Hibernate Validator, Lombok, Jackson JSR-310.

### Frontend
- **Framework & Core:** React, TypeScript, Vite.
- **UI & Styling:** Tailwind CSS, Lucide React, Shadcn/UI phong cách hiện đại.
- **State & Data Fetching:** TanStack Query v5, Axios.
- **Real-time Communication:** StompJS, SockJS-client.

### Cơ sở dữ liệu & Message Broker
- **TiDB Cloud Serverless:** Tương thích chuẩn MySQL 8.0, phân tán ngang, tự động mở rộng, quản lý schema độc lập cho từng service với cơ chế Least Privilege.
- **Apache Kafka (KRaft Mode):** Đảm bảo thứ tự theo partition key (`classSectionId`), độ trễ cực thấp.
- **Redis 7:** Lưu trữ user cache tức thì, xử lý Distributed Lock (`SET NX`) chống double-click.

---

## 📁 5. Cấu trúc Dự án (Project Structure)

```text
├── backend-course-registration/         # Source code Backend (Maven Multi-module)
│   ├── api-gateway/                     # Spring Cloud Gateway (Port 8080)
│   ├── auth-service/                    # Authentication & Authorization Service (Port 8083)
│   │   └── src/main/java/com/lvtn/authservice/
│   │       ├── auth/                    # Module Auth (Controller, Service, Entity, Repo)
│   │       ├── user/                    # Module User & Admin Management
│   │       └── config/                  # SecurityConfig & App configs
│   ├── course-service/                  # Course Catalog & Outbox Publisher (Port 8081)
│   ├── enrollment-service/              # Enrollment Intake & Seat Consumer (Port 8082)
│   ├── common-library/                  # Shared Events, Exceptions, Responses
│   ├── docker/                          # Docker compose cho môi trường cục bộ
│   ├── pom.xml                          # Parent Maven POM
│   └── .env                             # Cấu hình biến môi trường cục bộ
│
├── frontend-course-registration/        # Source code Frontend (React + Vite + TS)
│   ├── src/
│   │   ├── assets/                      # Hình ảnh, icons, styles
│   │   ├── components/                  # UI Components dùng chung (Header, Modal, Table...)
│   │   ├── contexts/                    # AuthContext, NotificationContext
│   │   ├── hooks/                       # Custom hooks (useEnrollment, useWebSocket...)
│   │   ├── pages/                       # Sinh viên: Đăng ký, TKB, Lịch sử | Admin: Quản lý
│   │   ├── services/                    # API client (Axios endpoints & STOMP client)
│   │   └── types/                       # TypeScript interfaces & DTO models
│   ├── package.json
│   └── vite.config.ts
│
├── PROJECT_HANDOFF.md                   # Tài liệu bàn giao & quy chuẩn kỹ thuật v3
└── README.md                            # Tài liệu giới thiệu tổng quan dự án
```

---

## 🚀 6. Hướng dẫn Khởi chạy (Getting Started)

### Điều kiện tiên quyết
- **JDK 21** trở lên.
- **Node.js 18+** & npm / pnpm / yarn.
- **Docker & Docker Compose** (để khởi động Kafka & Redis cục bộ nếu không dùng cloud).

---

### Bước 1: Khởi động Hạ tầng (Redis & Kafka)
Nếu chạy Redis và Kafka cục bộ qua Docker:
```bash
cd backend-course-registration/docker
docker compose up -d
```
> Kiểm tra Redis tại `localhost:6379`, Kafka tại `localhost:9092`.

---

### Bước 2: Khởi chạy Backend Microservices

1. **Cấu hình môi trường:**  
   Sao chép file mẫu và điền thông tin kết nối (TiDB Cloud, Kafka, Redis, JWT Secret):
   ```bash
   cd backend-course-registration
   cp .env.example .env
   ```

2. **Build thư viện dùng chung:**
   ```bash
   ./mvnw clean install -DskipTests
   ```

3. **Khởi chạy từng service (trên các tab Terminal riêng biệt):**
   ```bash
   # 1. Auth Service (Port 8083)
   ./mvnw spring-boot:run -pl auth-service

   # 2. API Gateway (Port 8080)
   ./mvnw spring-boot:run -pl api-gateway

   # 3. Course Service (Port 8081)
   ./mvnw spring-boot:run -pl course-service

   # 4. Enrollment Service (Port 8082)
   ./mvnw spring-boot:run -pl enrollment-service
   ```

4. **Kiểm tra Unit Test các service:**
   ```bash
   # Chạy test auth-service
   ./mvnw test -Dtest="AuthEntitiesTest,AuthServiceTest,JwtServiceTest,AuthControllerTest,RefreshLogoutServiceTest,UserServiceTest,UserAdminControllerTest" -pl auth-service

   # Chạy test common-library
   ./mvnw test -pl common-library
   ```

---

### Bước 3: Khởi chạy Frontend React

1. **Cài đặt dependencies:**
   ```bash
   cd frontend-course-registration
   npm install
   ```

2. **Cấu hình file `.env` Frontend:**
   ```properties
   VITE_API_GATEWAY_URL=http://localhost:8080
   VITE_WS_URL=http://localhost:8082/ws
   ```

3. **Chạy máy chủ phát triển (Development Server):**
   ```bash
   npm run dev
   ```
   > Ứng dụng sẽ sẵn sàng tại `http://localhost:5173`.

---

## 🚦 7. Trạng thái Triển khai (Project Roadmap)

- [x] **Giai đoạn 1:** Xây dựng nền tảng `common-library` (Response chuẩn, Exception Handler, Kafka Event Contracts).
- [x] **Giai đoạn 2.1:** Thiết kế JPA Entities & Repositories cho `auth-service` (User, RefreshToken, LoginAttempt).
- [x] **Giai đoạn 2.2:** Nghiệp vụ Auth & Chống Brute-Force (`/login`, `/refresh`, `/logout`, Admin lock/unlock user, Redis state synchronization).
- [ ] **Giai đoạn 2.3:** Hoàn thiện `api-gateway` (Global JWT Filter, forward identity headers).
- [ ] **Giai đoạn 3:** Xây dựng `course-service` & Outbox Poller đồng bộ dữ liệu lớp học phần sang Kafka.
- [ ] **Giai đoạn 4:** Triển khai `enrollment-service` (Intake API chống click-tặc, Allocation Consumer tranh chấp ghế nguyên tử, Sharded Outbox).
- [ ] **Giai đoạn 5:** Hoàn thiện giao diện Frontend React (TKB sinh viên, One-click Enrollment, WebSocket notification).

---

## 👥 Tác giả & Đóng góp
Dự án được xây dựng và phát triển phục vụ đề tài tốt nghiệp / nghiên cứu kiến trúc phân tán chịu tải cao.
Mọi đóng góp (Pull Request, Issue) đều được hoan nghênh!
