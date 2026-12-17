# Blueprint & Prompt สำหรับ Antigravity: ระบบหน้าบ้าน (React + TypeScript) เชื่อมต่อ Event Ticketing Microservices

เอกสารนี้ออกแบบมาให้ **คัดลอก Prompt ด้านล่างไปสั่งงานใน Antigravity** ได้ทันที เพื่อสร้างเว็บแอปพลิเคชันหน้าบ้านด้วย **React + TypeScript + Vite** ที่เชื่อมต่อกับทุกเส้นหลังบ้านของโปรเจกต์ `event-ticketing-platform` (Ports `8081` – `8084`)

## 1. ภาพรวมการเชื่อมต่อ (Frontend-to-Microservices Mapping)

ตั้งค่า Environment Variables ในไฟล์ `.env` (ผ่าน Vite) เพื่อให้สลับระหว่าง Local, Docker หรือ API Gateway ได้ง่าย:

```env
VITE_EVENT_API_URL=http://localhost:8081
VITE_BOOKING_API_URL=http://localhost:8082
VITE_PAYMENT_API_URL=http://localhost:8083
VITE_NOTIFICATION_API_URL=http://localhost:8084
```

| Service หลังบ้าน | Port | หน้าที่ฝั่ง React | Headers สำคัญที่ต้องแนบ |
| :--- | :--- | :--- | :--- |
| **`event-service`** | `8081` | แสดงรายการงานอีเวนต์, ค้นหา, ดูรายละเอียดรอบและโซนที่นั่งคงเหลือ | `X-Request-Id` |
| **`booking-service`** | `8082` | กดจองตั๋ว (เลือกโหมด Optimistic / Pessimistic / Atomic SQL ได้เพื่อทดสอบ), ดูประวัติการจองของตัวเอง | `Authorization: Bearer <token>`, **`Idempotency-Key` (UUID)**, `X-Request-Id` |
| **`payment-service`** | `8083` | ตรวจสอบสถานะการชำระเงิน / Health Check ของบริการตัดเงิน | `Authorization: Bearer <token>`, `X-Request-Id` |
| **`notification-service`** | `8084` | ดูสถานะ/Log การแจ้งเตือนล่าสุดหรือ Health Check (สำหรับหน้า Demo) | `X-Request-Id` |

## 2. แนวคิดสำคัญที่ต้องใส่ไว้ในฝั่ง React

* **Shared Axios Client & Interceptors:**
  * สร้าง `apiClient` แยกตาม Base URL ของแต่ละ Service หรือใช้ Utility กลางที่แนบ `X-Request-Id` (ด้วย `crypto.randomUUID()`) อัตโนมัติทุก Request เพื่อให้ไล่ Trace กับ `MDC` ใน Log ของฝั่ง Spring Boot ได้ตรงกัน
  * แนบ `Authorization: Bearer <token>` จาก Auth Context / Token Store อัตโนมัติ (ห้าม Hardcode Token ในโค้ด)
* **Idempotency-Key สำหรับการกดจอง:**
  * เมื่อผู้ใช้เปิดหน้ายืนยันการจอง หรือกดปุ่ม "ยืนยันการจอง" ให้สร้าง **`Idempotency-Key` (UUID)** เก็บไว้ต่อ 1 รายการสั่งซื้อ
  * หากเน็ตกระตุกหรือผู้ใช้เผลอกดปุ่มซ้ำ ระบบต้องส่ง **`Idempotency-Key` เดิม** ไปที่ `booking-service` และปิดปุ่ม (`disabled={isSubmitting}`) ระหว่างรอ Response
  * เมื่อจองสำเร็จหรือผู้ใช้เริ่มรายการจองใหม่ ค่อยล้าง Key เดิมแล้วสร้างใหม่
* **Security & UX Best Practices:**
  * แยก DTO / TypeScript `interface` ให้ตรงกับ Java `record` ของฝั่งหลังบ้าน
  * **ไม่ส่ง `userId` ไปใน Query/Body เพื่อสั่งดูประวัติของคนอื่น** (ให้หลังบ้านดึงจาก JWT Token กัน IDOR)
  * จัดการ Error State จาก `@RestControllerAdvice` (`ApiErrorResponse`) ของหลังบ้านมาแสดงข้อความที่อ่านง่ายบนหน้าจอ
  * จัดการ Loading State และ Abort/Cancel Request เมื่อเปลี่ยนหน้าเพื่อป้องกัน Race Condition
* **Production Build:**
  * สร้าง `Dockerfile` แบบ **Multi-stage Build** (Node.js Build → Nginx serve static files พร้อม `nginx.conf` สำหรับ SPA `try_files $uri $uri/ /index.html;`)

## 3. Prompt สำหรับคัดลอกไปสั่งใน Antigravity

```
คุณคือ Senior Frontend Engineer ที่เชี่ยวชาญ React 19+, TypeScript, Vite และ Tailwind CSS

กรุณาสร้างโปรเจกต์หน้าบ้านชื่อ **event-ticketing-web** ภายใต้โฟลเดอร์ `event-ticketing-platform/event-ticketing-web` เพื่อเชื่อมต่อกับ Microservices หลังบ้านทั้ง 4 ตัว (`event-service:8081`, `booking-service:8082`, `payment-service:8083`, `notification-service:8084`)

### Tech Stack ที่ต้องการ
- **React + TypeScript + Vite**
- **Tailwind CSS** (UI สะอาด ทันสมัย Responsive)
- **React Router** (จัดการหน้าเว็บ)
- **Axios** (HTTP Client พร้อม Interceptors)
- **Lucide React** (ไอคอน)

### โครงสร้างโฟลเดอร์ที่ต้องการ
event-ticketing-web/
├── .env.example                    # VITE_EVENT_API_URL, VITE_BOOKING_API_URL, ...
├── Dockerfile                      # Multi-stage build (Node -> Nginx)
├── nginx.conf                      # SPA fallback (try_files $uri $uri/ /index.html)
└── src/
    ├── api/
    │   ├── httpClient.ts           # Axios factory + Request Interceptor (X-Request-Id, Bearer Token)
    │   ├── eventApi.ts             # เชื่อมต่อ event-service (8081)
    │   ├── bookingApi.ts           # เชื่อมต่อ booking-service (8082) + Idempotency-Key
    │   ├── paymentApi.ts           # เชื่อมต่อ payment-service (8083)
    │   └── notificationApi.ts      # เชื่อมต่อ notification-service (8084)
    ├── types/
    │   ├── event.ts                # DTO Interfaces ตรงกับ event-service
    │   ├── booking.ts              # DTO Interfaces ตรงกับ booking-service
    │   └── apiError.ts             # Interface สำหรับ ApiErrorResponse
    ├── context/
    │   └── AuthContext.tsx         # จัดการ Mock JWT Bearer Token สำหรับทดสอบผ่านหน้าเว็บ
    ├── components/
    │   ├── Navbar.tsx              # เมนูนำทาง + แสดงสถานะ Token/User ปัจจุบัน
    │   ├── ErrorAlert.tsx          # แสดง Error จากหลังบ้านอย่างชัดเจน
    │   └── ServiceStatusBadge.tsx  # แสดงสถานะ /actuator/health ของแต่ละ Service
    └── pages/
        ├── EventsPage.tsx          # หน้าแสดงรายการอีเวนต์และค้นหา (GET event-service)
        ├── EventDetailPage.tsx     # ดูรายละเอียดรอบ/โซนที่นั่ง + ฟอร์มจองตั๋ว
        ├── MyBookingsPage.tsx      # ประวัติการจองของฉัน (อิงสิทธิ์จาก Bearer Token กัน IDOR)
        └── SystemStatusPage.tsx    # เช็ก Health ของทั้ง 4 Microservices และดู Request ID ล่าสุด

### ข้อกำหนดสำคัญด้านการเชื่อมต่อและฟีเจอร์
1. **หน้า `EventsPage` และ `EventDetailPage`:**
   - ดึงรายการอีเวนต์และรายละเอียดโซนที่นั่งจาก `event-service` (`http://localhost:8081`)
   - แสดงจำนวนที่นั่งคงเหลือ (`remaining / capacity`) แบบชัดเจน
   - ในหน้าจองตั๋ว ให้มีตัวเลือกโหมดการจองเพื่อทดลองทดสอบกับหลังบ้านได้ทั้ง 3 แบบ:
     - `Optimistic Locking`
     - `Pessimistic Locking`
     - `Atomic SQL`
2. **การป้องกันการกดซ้ำ (`Idempotency-Key`):**
   - สร้างปุ่ม "ยืนยันการจอง" ที่แนบ Header `Idempotency-Key` (UUID) ไปกับ `booking-service`
   - ปิดปุ่ม (`disabled`) ขณะกำลังส่งคำขอ และมีปุ่มเสริม **"ทดสอบยิงซ้ำด้วย Key เดิม (Idempotency Test)"** เพื่อให้ผู้ใช้ทดลองกดทดสอบได้ว่าหลังบ้านไม่ตัดโควตาซ้ำจริง
3. **การติดตาม Request (`X-Request-Id` -> `MDC`):**
   - ทุก Axios Request ต้องแนบ Header `X-Request-Id: crypto.randomUUID()`
   - แสดง `X-Request-Id` ล่าสุดบน UI (เช่นใน Toast หรือมุมล่าง) เพื่อให้ผู้พัฒนานำไปค้นหาใน Log ของ Spring Boot ได้ทันที
4. **การจัดการ Authentication / Mock JWT (กัน IDOR):**
   - มีหน้าหรือ Modal เล็กๆ สำหรับใส่/สลับ `Bearer Token` (เพื่อจำลอง User A / User B ได้สะดวกเหมือนใน Swagger UI)
   - ห้ามส่ง `userId` จาก Frontend ไปเพื่อดึงประวัติการจองของผู้อื่น ให้ใช้ Token ใน Header อย่างเดียว
5. **Global Error Handling:**
   - ดักจับ HTTP `400`, `401`, `403`, `409` (Conflict/ที่นั่งเต็ม/Optimistic lock), และ `500` จาก `ApiErrorResponse` และแสดงข้อความภาษาไทยที่เข้าใจง่าย

### สิ่งที่ต้องส่งมอบ
1. โค้ดครบทุกไฟล์ตามโครงสร้างข้างต้น ไม่มี TypeScript Error
2. ใส่ Comment ภาษาไทยสั้นๆ ในจุดสำคัญ (การแนบ `Idempotency-Key`, การแนบ `X-Request-Id`, การป้องกันการกดซ้ำ)
3. สร้างไฟล์ `README.md` อธิบายวิธีรัน (`npm install`, `npm run dev`), การตั้งค่า `.env` และวิธีเชื่อมต่อกับหลังบ้านทั้ง 4 Services รวมถึงการแก้ไข CORS ถ้าจำเป็น
```

## 4. ลำดับการทดลองทดสอบร่วมกับหลังบ้าน

1. ตรวจสอบว่าหลังบ้านทั้ง 4 Services (`8081`–`8084`) และ `docker-compose up -d` ทำงานอยู่
2. รันหน้าบ้าน:
   ```bash
   cd event-ticketing-web
   cp .env.example .env
   npm install
   npm run dev
   ```
3. ทดสอบสถานการณ์สำคัญจากหน้าเว็บ:
   * เปิดหน้า **Events** → เลือกงานอีเวนต์และโซนที่นั่ง
   * ลองกด **ยืนยันการจอง** และทดลองปุ่ม **ยิงซ้ำด้วย Key เดิม** → ตรวจดูว่าโควตาไม่ถูกหักซ้ำ
   * สลับดู `X-Request-Id` บนหน้าจอแล้วนำไปค้นใน Log ของ `booking-service`, `payment-service`, และ `notification-service`
   * เปิดหน้า **System Status** เพื่อดูสถานะ `/actuator/health` ของทุก Microservice