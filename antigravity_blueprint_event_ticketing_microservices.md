# Blueprint & Prompt สำหรับ Antigravity: ระบบจองตั๋วงานอีเวนต์ (Event Ticketing Microservices)

เอกสารนี้ออกแบบมาให้สามารถ **คัดลอก Prompt ด้านล่างไปสั่งงานใน Antigravity** ได้ทันที เพื่อสร้างโปรเจกต์ **Event Ticketing Platform** แบบ Microservices ที่รวบรวมทุกหัวข้อสำคัญสำหรับสาย **Backend (Java / Kotlin + Spring Boot)** พร้อม **Swagger / OpenAPI** สำหรับทดลองยิง API ได้จริง

---

## 1. ภาพรวมสถาปัตยกรรม (Microservices Overview)

แบ่งออกเป็น **4 Services** ตามหน้าที่ เพื่อฝึกใช้เทคโนโลยีและแนวคิดสถาปัตยกรรมที่แตกต่างกันในแต่ละ Service:

1. **`event-service` (Port `8081`) — สถาปัตยกรรม: Layered Architecture + `JdbcTemplate` + `RowMapper`**
   * จัดการข้อมูลงานอีเวนต์, รอบการแสดง, และโซนที่นั่ง
   * ใช้ **SQL + `NamedParameterJdbcTemplate` + Custom `RowMapper`** เพื่อควบคุม SQL เอง
   * ใช้ **Flyway** จัดการ Migration (`V1__init_events.sql`, `V2__add_indexes.sql`)
   * ใช้ **Java `record`** (หรือ Kotlin `data class`) และ **Bean Validation (`@Valid`)**

2. **`booking-service` (Port `8082`) — สถาปัตยกรรม: Hexagonal Architecture (Ports & Adapters)**
   * จัดการการจองตั๋ว, ตัดโควตา/สต็อก, ป้องกันการจองเกินและจองซ้ำ
   * แยกโครงสร้างชัดเจน: `domain/`, `application/port/in/`, `application/port/out/`, `application/service/`, `infrastructure/`
   * **Concurrency & Locking:**
     * ใช้ **Optimistic Locking (`@Version` + `@Retryable` อยู่นอก `@Transactional`)** สำหรับการอัปเดตสถานะการจองทั่วไป
     * ใช้ **Pessimistic Locking (`SELECT ... FOR UPDATE`)** เรียงลำดับ ID ก่อนล็อก เพื่อป้องกัน Deadlock
     * ใช้ **Atomic SQL** (`UPDATE ... SET remaining = remaining - 1 WHERE id = :id AND remaining > 0`) สำหรับตัดโควตาที่นั่งแบบเร็ว
   * **Idempotency:** รับ Header `Idempotency-Key` (UUID) และบันทึก/เช็กด้วย Unique Constraint เพื่อป้องกันการยิง `POST` ซ้ำ
   * **Transactional Outbox / Event Publishing:** บันทึกสถานะแล้วส่ง Event `booking.created` เข้า **Kafka** หลัง Commit

3. **`payment-service` (Port `8083`) — สถาปัตยกรรม: Event-Driven Consumer (Kafka) + Resilience**
   * รับฟัง Event จาก Kafka (`booking.created`) ด้วย **Consumer Group** ที่ชัดเจน (`payment-group`)
   * ทำ **Idempotent Consumer** (เช็ก `eventId` ในตาราง `processed_events` ก่อนทำงาน)
   * ตั้งค่า **Retry + Dead Letter Topic (`booking.created.dlt`)**
   * จำลองการเรียก Payment Gateway **นอก `@Transactional`** และส่ง Event `payment.completed` หรือ `payment.failed` (เพื่อคืนสต็อก)

4. **`notification-service` (Port `8084`) — สถาปัตยกรรม: Event-Driven Consumer (Fan-out คนละ Group)**
   * Subscribe Topic เดียวกันแต่ตั้ง **`group.id = "notification-group"`** แยกจาก `payment-group`
   * จำลองการส่งอีเมล/แจ้งเตือนยืนยันการจอง โดยไม่บล็อก Transaction ของบริการอื่น

*(หมายเหตุ: มี `docker-compose.yml` ที่ Root สำหรับรัน PostgreSQL, Kafka, และเครื่องมือเสริมให้ง่ายต่อการทดสอบ)*

---

## 2. มาตรฐานที่ทุก Service ต้องมีเหมือนกัน

* **Swagger / OpenAPI 3 (`springdoc-openapi-starter-webmvc-ui`):**
  * เข้าใช้งานได้ที่ `/swagger-ui.html` ของแต่ละ Service
  * ใส่ `@Tag`, `@Operation`, และตัวอย่าง Request/Response DTO พร้อมรองรับการใส่ **`Authorization: Bearer <token>`** และ **`Idempotency-Key`** บน Swagger UI
* **Monitoring & Logging (`SLF4J`, `MDC`, `Micrometer`):**
  * ใช้ `SLF4J` แบบ Parameterized Logging (`log.info("Booking created id={}", id)`) ห้าม Log ข้อมูลลับ
  * สร้าง Filter/Interceptor ใส่ **`requestId` / `traceId` ลง `MDC`** และเรียก **`MDC.remove(...)` ใน `finally` เสมอ**
  * ใช้ **`Micrometer`** วัด `Counter` (เช่น `booking.created.total`, `booking.failed.total`) และ `Timer` (ระยะเวลาจอง) — **ห้ามใส่ `userId` หรือ `bookingId` เป็น Tag (ป้องกัน High Cardinality)**
  * เปิด `/actuator/health` และ `/actuator/metrics`
* **Secure Coding (OWASP):**
  * ป้องกัน **SQL Injection** ด้วย Parameterized Query (`:param` / `?`) เสมอ
  * ป้องกัน **IDOR** ด้วยการดึง `currentUserId` จาก Security Context / Mock JWT Token แทนการรับ `userId` จาก Query/Body มาเชื่อตรงๆ
  * ป้องกัน **Mass Assignment** ด้วยการแยก DTO (`record` / `data class`) ออกจาก JPA Entity ทั้งขาเข้าและขาออก
  * ใช้ `@RestControllerAdvice` สำหรับ Global Exception Handling คืนรูปแบบ Error มาตรฐานเดียวกัน
* **Testing:**
  * เขียน **Unit Test (`JUnit 5` + `Mockito` / `MockK`)** อย่างน้อย Service ละ 1 คลาส ครอบคลุมทั้ง Happy path, Edge case, Error case และ Idempotency/Unauthorized case
* **DevOps Basics:**
  * มี `Dockerfile` (Multi-stage build) ในแต่ละ Service และ `docker-compose.yml` ที่ Root

---

## 3. Prompt สำหรับคัดลอกไปสั่งใน Antigravity

```text
คุณคือ Senior Backend Software Architect ที่เชี่ยวชาญ Java 21/25 (หรือ Kotlin) และ Spring Boot 3.4+

กรุณาสร้างโปรเจกต์ต้นแบบ **Event Ticketing Microservices Platform (ระบบจองตั๋วงานอีเวนต์)** แบบ Monorepo ภายใต้โฟลเดอร์ปัจจุบัน โดยมีโครงสร้างสะอาดพร้อมรันทดสอบได้จริง และมีไฟล์ `README.md` อธิบายวิธีรันและ URL ของ Swagger UI ของทุก Service

### โครงสร้างโฟลเดอร์ที่ต้องการ
event-ticketing-platform/
├── docker-compose.yml          # PostgreSQL + Kafka (KRaft mode)
├── README.md                   # วิธีรัน, ภาพรวม Architecture, และลิงก์ Swagger UI
├── event-service/              # Port 8081: Layered + JdbcTemplate + RowMapper + Flyway
├── booking-service/            # Port 8082: Hexagonal (Ports & Adapters) + Locking + Idempotency + Kafka Producer
├── payment-service/            # Port 8083: Kafka Consumer (payment-group) + Idempotent Consumer + Retry/DLT
└── notification-service/       # Port 8084: Kafka Consumer (notification-group)

### รายละเอียดข้อกำหนดแต่ละ Service

#### 1. `event-service` (Port 8081)
- ใช้ **Layered Architecture** (`controller`, `service`, `repository`, `dto`, `config`)
- ใช้ **Flyway** สร้างตาราง `events` และ `ticket_zones` (มีคอลัมน์ `id`, `event_id`, `zone_name`, `capacity`, `remaining`, `version`) พร้อม Index บน `status` และ `event_date` และไฟล์ Seed ข้อมูลตัวอย่าง
- ใช้ **`NamedParameterJdbcTemplate` + Custom `RowMapper`** ในการ Query ข้อมูล (ห้ามต่อ String SQL เพื่อป้องกัน SQL Injection)
- ใช้ Java `record` สำหรับ Request/Response DTOs พร้อม `@Valid`
- มี Swagger UI (`/swagger-ui.html`) พร้อม `@Tag` และ `@Operation`

#### 2. `booking-service` (Port 8082)
- ใช้ **Hexagonal Architecture (Ports & Adapters)**:
  - `domain/` (Model & Business Exceptions)
  - `application/port/in/` (Use Case Interface)
  - `application/port/out/` (Outbound Ports: QuotaPort, BookingRepositoryPort, EventPublisherPort, IdempotencyPort)
  - `application/service/` (Use Case Implementation)
  - `infrastructure/web/` (REST Controller, DTO, Swagger Config)
  - `infrastructure/persistence/` (JPA & JdbcTemplate Adapters + Flyway)
  - `infrastructure/messaging/` (Kafka Producer Adapter)
- **Concurrency & Locking:**
  - มี Endpoint สาธิต **Optimistic Locking** (`@Version` + `@Retryable` โดยวาง `@Retryable` อยู่นอก `@Transactional`)
  - มี Endpoint สาธิต **Pessimistic Locking** (`SELECT ... FOR UPDATE`) ที่เรียงลำดับ ID ก่อนล็อกเพื่อป้องกัน Deadlock
  - มี Endpoint สาธิต **Atomic SQL** (`UPDATE ticket_zones SET remaining = remaining - :qty WHERE id = :zoneId AND remaining >= :qty`)
- **Idempotency:** รับ Header `Idempotency-Key` (UUID) และตรวจสอบผ่านตาราง `idempotency_keys` (Unique Constraint) ก่อนสร้างการจอง
- **Security (OWASP):** ดึง `currentUserId` จาก SecurityContext / JWT Bearer (อนุญาตให้ใส่ผ่าน Swagger UI) เพื่อป้องกัน IDOR และห้ามรับ `@Entity` เข้า Controller โดยตรง
- **Async Event:** ส่ง `BookingCreatedEvent` (มี `eventId`, `bookingId`, `zoneId`, `qty`, `userId`) เข้า Kafka Topic `booking.created` หลังจาก Transaction Commit เสร็จ (`AFTER_COMMIT`)
- **Thread Safety:** Service ทุกตัวต้องเป็น Stateless (ห้ามเก็บ Mutable State ใน Field ของ Singleton Bean)

#### 3. `payment-service` (Port 8083)
- ฟัง Topic `booking.created` ด้วย `group.id = "payment-group"`
- ทำ **Idempotent Consumer** เช็ก `eventId` ในตาราง `processed_events` ก่อนประมวลผล
- จำลองการตัดเงิน **นอก `@Transactional`** เพื่อไม่ให้ DB Lock ค้างนาน
- ตั้งค่า Retry และ Dead Letter Topic (`booking.created.dlt`) เมื่อประมวลผลพลาด
- ส่ง Event `payment.completed` หรือ `payment.failed` กลับเข้า Kafka

#### 4. `notification-service` (Port 8084)
- ฟัง Topic `booking.created` และ `payment.completed` ด้วย `group.id = "notification-group"` (แยกจาก `payment-group` เพื่อแสดงการทำงานแบบ Fan-out บน Topic เดียวกัน)
- บันทึก Log แจ้งเตือนแบบ Parameterized (`SLF4J`) โดยไม่ Log ข้อมูลลับ

### ข้อกำหนดกลางสำหรับทุก Service
1. **Swagger / OpenAPI 3:** เพิ่ม `springdoc-openapi-starter-webmvc-ui` และตั้งค่าให้ทดสอบ Bearer Token และ `Idempotency-Key` บน `/swagger-ui.html` ได้
2. **Observability:**
   - ใส่ Filter ดักจับหรือสร้าง `X-Request-Id` ใส่ **`MDC`** และ **`MDC.remove("requestId")` ใน `finally` เสมอ**
   - เพิ่ม **`Micrometer`** `Counter` และ `Timer` พร้อม Tag ที่ปลอดภัย (ห้ามใช้ `userId`/`bookingId` เป็น Tag)
   - เปิด Actuator `/actuator/health` และ `/actuator/metrics`
3. **Global Exception Handling:** สร้าง `@RestControllerAdvice` คืนรูปแบบ `ApiErrorResponse` มาตรฐานเดียวกัน
4. **Unit Tests:** เขียน Unit Test (`JUnit 5` + `Mockito`) ทดสอบ Use Case/Service ครอบคลุม Happy path, Edge case, Error case, และ Idempotency/Unauthorized case
5. **Docker:** สร้าง `Dockerfile` แบบ Multi-stage build ในแต่ละ Service

### สิ่งที่ต้องส่งมอบ
1. สร้างโครงสร้างโฟลเดอร์และไฟล์โค้ดทั้งหมดให้ครบถ้วน ไม่มี Compile Error
2. ใส่ Comment ภาษาไทยสั้นๆ ในจุดสำคัญ (เช่น การวาง `@Retryable` นอก `@Transactional`, การล้าง `MDC`, การกัน IDOR, การป้องกัน SQL Injection)
3. สรุปคำสั่งรัน `docker-compose up -d` และลิงก์ Swagger UI ของทุก Service ในตอนท้าย
```

---

## 4. ลำดับการทดลองทดสอบหลัง Antigravity สร้างเสร็จ

1. รัน Infrastructure: `docker-compose up -d`
2. รันทั้ง 4 Services (`./mvnw spring-boot:run`)
3. เปิด Swagger UI เพื่อทดลองยิง API:
   * `event-service`: `http://localhost:8081/swagger-ui.html`
   * `booking-service`: `http://localhost:8082/swagger-ui.html`
   * `payment-service`: `http://localhost:8083/swagger-ui.html`
   * `notification-service`: `http://localhost:8084/swagger-ui.html`
4. ทดลองเคสสำคัญ:
   * ยิงจองซ้ำด้วย `Idempotency-Key` เดิม → ต้องไม่ตัดโควตาซ้ำ
   * ยิงดูประวัติการจองโดยเปลี่ยน `userId` → ต้องถูกปฏิเสธ (กัน IDOR)
   * ดู Log ของทั้ง `payment-service` และ `notification-service` → ต้องเห็น `requestId` จาก `MDC` และทั้ง 2 กลุ่มได้รับ Event เดียวกัน