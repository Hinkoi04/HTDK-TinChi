# 🎓 Course Registration System (Microservices & Event-Driven)

> Một bản Proof of Concept (POC) giải quyết bài toán "sập server" khi sinh viên đăng ký tín chỉ, áp dụng luồng xử lý bất đồng bộ để chịu tải cao như một hệ thống Flash Sale thực thụ.

## 💡 Bài toán & Giải pháp
Mỗi dịp đầu học kỳ, hệ thống của các trường Đại học thường xuyên bị sập hoặc quá tải do hàng ngàn sinh viên truy cập cùng lúc. Dự án này mô phỏng lại quy trình đăng ký học phần, nhưng áp dụng **Kiến trúc Microservices** và **Apache Kafka** để:
- **Load Leveling (Giảm xóc):** Hứng lượng request khổng lồ và đưa vào hàng đợi, giúp Database không bị quá tải.
- **Tuần tự hóa (Sequential Processing):** Xử lý cấp phát chỗ ngồi chính xác 100%, chặn đứng lỗi đăng ký lố (Over-enrollment) bằng Kafka Partitioning.
- **Chống Spam:** Dùng Redis chặn sinh viên click đúp liên tục (Idempotency).

## 🚀 Tính năng nổi bật
- Phân tán hệ thống thành các service độc lập: `Course Service`, `Enrollment Service`, `Seat Allocation Service`, `Notification Service`.
- Cập nhật kết quả đăng ký cho sinh viên theo thời gian thực qua **WebSocket (STOMP)**.
- Đảm bảo tính nhất quán dữ liệu (Data Consistency) phân tán mà không cần dùng Database Locks phức tạp.
- (Dự kiến) Vượt qua bài test tải **3.000 requests/giây** mà không sai lệch sĩ số.

## 🛠️ Tech Stack
- **Backend:** Java 17, Spring Boot 3, Spring Cloud
- **Message Broker:** Apache Kafka (KRaft mode)
- **Database & Cache:** MySQL, Redis
- **Frontend:** ReactJS, Tailwind CSS
- **Hạ tầng:** Docker, Docker Compose

## 🚦 Khởi chạy dự án (Quick Start)
Chỉ cần 1 lệnh để khởi động toàn bộ hạ tầng (Kafka, MySQL, Redis):
```bash
cd deployment
docker-compose up -d
```
*Giao diện quản lý Kafka UI có thể truy cập tại `http://localhost:8080`*