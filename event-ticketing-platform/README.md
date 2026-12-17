# Event Ticketing Microservices Platform (Java 21 + Spring Boot 3.4)

โปรเจกต์ต้นแบบ **ระบบจองตั๋วงานอีเวนต์ (Event Ticketing Platform)** แบบ Microservices Monorepo ที่พัฒนาด้วย **Java 21** และ **Spring Boot 3.4.5** ครอบคลุมทุกหัวข้อสำคัญของ Backend Architecture, Concurrency & Locking, Event-Driven (Kafka), Observability และ Secure Coding (OWASP)

---

## 1. ภาพรวมสถาปัตยกรรม (Architecture Overview)

```text
event-ticketing-platform/
├── docker-compose.yml          # PostgreSQL 16 + Apache Kafka 3.9 (KRaft mode) + Kafka UI
├── pom.xml                     # Root Maven Aggregator (รัน test/build ทั้ง 4 services พร้อมกันได้)
├── README.md
├── event-service/              # Port 8081: Layered + NamedParameterJdbcTemplate + RowMapper + Flyway
├── booking-service/            # Port 8082: Hexagonal (Ports & Adapters) + Locking + Idempotency + Kafka AFTER_COMMIT
├── payment-service/            # Port 8083: Kafka Consumer (payment-group) + Idempotent Consumer + Retry/DLT
└── notification-service/       # Port 8084: Kafka Consumer Fan-out (notification-group)
```

| Service | Port | สถาปัตยกรรม & จุดเด่น | Swagger UI |
| :--- | :---: | :--- | :--- |
| **`event-service`** | `8081` | Layered Architecture, `NamedParameterJdbcTemplate` + Custom `RowMapper`, Flyway (`V1`–`V3` + Indexes + Seed), Java `record` + `@Valid` | http://localhost:8081/swagger-ui.html |
| **`booking-service`** | `8082` | Hexagonal Architecture (`domain`, `application/port/in`, `application/port/out`, `application/service`, `infrastructure`), Atomic SQL, Pessimistic `SELECT ... FOR UPDATE` (เรียง ID กัน Deadlock), Optimistic `@Version` + `@Retryable` นอก `@Transactional`, `Idempotency-Key`, Transactional Outbox + Kafka `AFTER_COMMIT`, รับผล `payment.completed`/`payment.failed` (คืนสต็อกอัตโนมัติ) | http://localhost:8082/swagger-ui.html |
| **`payment-service`** | `8083` | Event-Driven Kafka Consumer (`group.id = payment-group`), Idempotent Consumer (`processed_events`), เรียก Payment Gateway **นอก `@Transactional`**, Retry 2 ครั้ง + Dead Letter Topic (`booking.created.dlt`), ส่ง `payment.completed` / `payment.failed` | http://localhost:8083/swagger-ui.html |
| **`notification-service`** | `8084` | Event-Driven Fan-out Consumer (`group.id = notification-group`) ฟัง `booking.created`, `payment.completed`, `payment.failed` แยกกลุ่มจาก `payment-group`, Parameterized SLF4J Logging (ไม่ Log ข้อมูลลับ) | http://localhost:8084/swagger-ui.html |
| **Kafka UI** | `8090` | ดู Topics (`booking.created`, `booking.created.dlt`, `payment.completed`, `payment.failed`) และ Consumer Groups | http://localhost:8090 |

---

## 2. มาตรฐานที่มีครบทุก Service

- **Swagger / OpenAPI 3 (`springdoc-openapi-starter-webmvc-ui`)**: รองรับ `Authorization: Bearer <token>` และ `Idempotency-Key` พร้อม Endpoint `POST /api/v1/auth/dev-token` สำหรับออก Mock JWT Token ทดสอบได้ทันที
- **Observability (`SLF4J`, `MDC`, `Micrometer`, `Actuator`)**:
  - `RequestIdMdcFilter` สร้างหรือรับ Header `X-Request-Id` ใส่ `MDC` และล้างด้วย `MDC.remove("requestId")` ใน `finally` เสมอ (รวมถึงบน Kafka Consumer Thread)
  - ส่งต่อ `X-Request-Id` ผ่าน Kafka Header เพื่อไล่ Trace ข้าม `booking-service` -> `payment-service` / `notification-service`
  - Micrometer `Counter` และ `Timer` ใช้เฉพาะ Low-Cardinality Tags (ห้ามใส่ `userId` หรือ `bookingId` เป็น Tag)
  - เปิด Actuator: `/actuator/health` และ `/actuator/metrics`
- **Secure Coding (OWASP)**:
  - **SQL Injection Prevention**: Parameterized Query (`:param`) 100% ไม่มี String Concatenation
  - **IDOR Prevention**: ดึง `currentUserId` จาก `SecurityContext` (JWT) และตรวจสิทธิ์ความเป็นเจ้าของทุก Endpoint
  - **Mass Assignment Prevention**: แยก DTO (Java `record`) ออกจาก JPA Entity ทั้งขาเข้าและขาออก
  - **Standardized Error Response**: `@RestControllerAdvice` คืน `ApiErrorResponse` รูปแบบเดียวกันทุก Service
- **DevOps & Testing**:
  - Multi-stage `Dockerfile` ในทุก Service
  - Unit Tests (`JUnit 5` + `Mockito`) ครบทุก Service (Happy path, Edge case, Error case, Idempotency, IDOR/Unauthorized)

---

## 3. วิธีรันและทดสอบระบบ

รองรับการรัน **2 แบบ** ตามความสะดวก โดย URL ของ Swagger UI และเคสการทดสอบทุกอย่างใช้งานเหมือนกันทั้งหมด:

### แบบที่ 1 (แนะนำ): รันทุก Service + Infrastructure บน Docker ในคำสั่งเดียว

```bash
cd event-ticketing-platform
docker compose up -d --build
```

ระบบจะเรียงลำดับการเปิดให้อัตโนมัติผ่าน Healthcheck:
1. `postgres` + `kafka` (รอจน `healthy`)
2. `event-service` (รัน Flyway สร้างตารางและ Seed ข้อมูลตัวอย่าง แล้วรอจน `healthy`)
3. `booking-service`, `payment-service`, `notification-service`, `kafka-ui`

ตรวจสอบสถานะและดู Log ข้าม Service (เห็น `requestId` จาก `MDC` และ Fan-out):

```bash
docker compose ps
docker compose logs -f booking-service payment-service notification-service
```

ปิดและลบ Container (หากต้องการล้าง DB เริ่มใหม่ให้เติม `-v`):

```bash
docker compose down
# หรือเริ่มฐานข้อมูลใหม่ทั้งหมด:
# docker compose down -v
```

### แบบที่ 2 (Local Dev): รันเฉพาะ Infrastructure บน Docker + รัน 4 Services ด้วย Maven Wrapper

```bash
# 1. รันเฉพาะ PostgreSQL, Kafka และ Kafka UI
cd event-ticketing-platform
docker compose up -d postgres kafka kafka-ui

# 2. รันแต่ละ Service แยก Terminal (แนะนำรัน event-service ก่อน)
cd event-service        && ./mvnw spring-boot:run   # Windows: .\mvnw.cmd spring-boot:run
cd booking-service      && ./mvnw spring-boot:run   # Windows: .\mvnw.cmd spring-boot:run
cd payment-service      && ./mvnw spring-boot:run   # Windows: .\mvnw.cmd spring-boot:run
cd notification-service && ./mvnw spring-boot:run   # Windows: .\mvnw.cmd spring-boot:run
```

### การรัน Unit Tests ทั้งหมด

```powershell
# Windows (PowerShell / CMD)
.\mvnw.cmd test

# macOS / Linux
./mvnw test
```

---

## 4. ลำดับการทดลองทดสอบเคสสำคัญผ่าน Swagger UI

1. **ดูงานอีเวนต์และโควตาเริ่มต้น** ที่ http://localhost:8081/swagger-ui.html
   - ยิง `GET /api/v1/events/1` จะเห็น `VIP Front Row` (id=`1`, `remaining=100`) และ `Regular Standing` (id=`2`, `remaining=500`)

2. **ออก JWT Token สำหรับ `user-1`** ที่ http://localhost:8082/swagger-ui.html
   - ยิง `POST /api/v1/auth/dev-token` ด้วย `{"userId": "user-1", "role": "USER"}`
   - คัดลอก `accessToken` ไปวางในปุ่ม **Authorize** (มุมขวาบนของ Swagger UI)

3. **ทดสอบ Atomic SQL + Idempotency-Key + Kafka Fan-out**
   - ยิง `POST /api/v1/bookings/atomic` โดยใส่ Header `Idempotency-Key: 11111111-1111-1111-1111-111111111111` และ Body `{"zoneId": 1, "qty": 2}`
   - **ทดสอบยิงซ้ำด้วย `Idempotency-Key` เดิม** -> ระบบคืน Booking เดิมโดยไม่ตัดโควตาซ้ำ (`remaining` ที่ `event-service` ต้องลดลงเพียง `2` จาก `100` เหลือ `98`)
   - **ดู Log ของ `payment-service` และ `notification-service`** -> จะเห็น `requestId` เดียวกันจาก `MDC` และทั้ง 2 Consumer Group (`payment-group`, `notification-group`) ได้รับ Event `booking.created` พร้อมกัน (Fan-out)
   - ยิง `GET /api/v1/bookings/me` -> สถานะจะถูกอัปเดตเป็น `CONFIRMED` หลัง `payment.completed`

4. **ทดสอบ Pessimistic Locking (`SELECT ... FOR UPDATE` เรียง ID กัน Deadlock)**
   - ยิง `POST /api/v1/bookings/pessimistic` ด้วย `Idempotency-Key: 22222222-2222-2222-2222-222222222222` และ Body `{"items": [{"zoneId": 2, "qty": 1}, {"zoneId": 1, "qty": 1}]}` (ส่ง zoneId แบบไม่เรียง ระบบจะเรียง `1 -> 2` อัตโนมัติก่อนล็อกแถว)

5. **ทดสอบ Optimistic Locking (`@Version` + `@Retryable` นอก `@Transactional`)**
   - ยิง `PATCH /api/v1/bookings/{bookingId}/status` ด้วย `{"status": "CANCELLED"}` -> `version` จะเพิ่มขึ้นและคืนโควตาที่นั่งกลับเข้า `ticket_zones`

6. **ทดสอบการป้องกัน IDOR**
   - ออก Token ใหม่ให้ `user-2` ด้วย `POST /api/v1/auth/dev-token` (`{"userId": "user-2", "role": "USER"}`)
   - เปลี่ยน Token ในปุ่ม **Authorize** แล้วลองยิง `GET /api/v1/bookings/{bookingId_of_user1}` -> ระบบจะปฏิเสธด้วย **`403 Forbidden`**

7. **ทดสอบ Payment Failed (คืนสต็อกอัตโนมัติ) และ Retry + Dead Letter Topic (`booking.created.dlt`)**
   - จอง `qty: 12` (ค่าตั้งแต่ `10` ขึ้นไป ยกเว้น `19`) -> `payment-service` จำลองบัตรไม่ผ่าน ส่ง `payment.failed` -> `booking-service` เปลี่ยนสถานะเป็น `CANCELLED` และคืนสต็อกอัตโนมัติ
   - จอง `qty: 19` -> `payment-service` จำลอง Gateway ล่มชั่วคราว ระบบจะ Retry 2 ครั้ง แล้วส่งข้อความเข้า Topic **`booking.created.dlt`** (ตรวจสอบได้ใน Kafka UI ที่ http://localhost:8090)

8. **ตรวจสอบ Observability / Metrics**
   - `http://localhost:8082/actuator/health`
   - `http://localhost:8082/actuator/metrics/booking.created.total`
   - `http://localhost:8082/actuator/metrics/booking.create.duration`
   - `http://localhost:8083/actuator/metrics/payment.completed.total`
   - `http://localhost:8084/actuator/metrics/notification.sent.total`
