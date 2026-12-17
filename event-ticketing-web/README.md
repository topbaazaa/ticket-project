# Event Ticketing Web — React 19 + TypeScript + Vite + Tailwind CSS v4

เว็บแอปพลิเคชันหน้าบ้าน (โฟลเดอร์แยก `event-ticketing-web/`) สำหรับเชื่อมต่อกับ **Event Ticketing Microservices Platform** (`event-service:8081`, `booking-service:8082`, `payment-service:8083`, `notification-service:8084`)

---

## 1. สถาปัตยกรรมหน้าบ้าน (แยก Layer ชัดเจน)

```text
event-ticketing-web/
├── .env.example                 # ตัวอย่างตัวแปรเชื่อมต่อ Backend 4 Services
├── Dockerfile                   # Multi-stage build (Node 22 -> Nginx 1.27)
├── docker-compose.yml           # รันหน้าบ้านบน Docker ที่ http://localhost:3000
├── nginx.conf                   # SPA fallback (try_files $uri $uri/ /index.html)
└── src/
    ├── config/                  # Environment Variables (env.ts)
    ├── types/                   # TypeScript Interfaces ตรงกับ Java record ของแต่ละ Service
    ├── services/                # ชั้นสื่อสาร API (ไม่มี React dependency)
    │   ├── http/                # httpClient (Interceptors), tokenStore, requestTraceStore, errorNormalizer
    │   ├── authService.ts       # ออก Mock JWT Token (/api/v1/auth/dev-token)
    │   ├── eventService.ts      # เชื่อมต่อ event-service (8081)
    │   ├── bookingService.ts    # เชื่อมต่อ booking-service (8082) + Idempotency-Key
    │   ├── paymentService.ts    # เชื่อมต่อ payment-service (8083)
    │   ├── notificationService.ts # เชื่อมต่อ notification-service (8084)
    │   └── healthService.ts     # เช็ก /actuator/health ของทั้ง 4 Services
    ├── context/                 # AuthContext (JWT Bearer Token) + TraceContext (X-Request-Id)
    ├── hooks/                   # Custom Hooks แยก Business Logic + AbortController ออกจาก JSX
    ├── components/              # Reusable UI แยกตามหมวด (layout, common, auth, events, booking, system)
    └── pages/                   # Pages หลัก (EventsPage, EventDetailPage, MyBookingsPage, SystemStatusPage)
```

---

## 2. การตั้งค่า `.env`

```env
VITE_EVENT_API_URL=http://localhost:8081
VITE_BOOKING_API_URL=http://localhost:8082
VITE_PAYMENT_API_URL=http://localhost:8083
VITE_NOTIFICATION_API_URL=http://localhost:8084
```

> **หมายเหตุเรื่อง CORS:** Backend ทั้ง 4 Services ใน `event-ticketing-platform` ได้ตั้งค่า CORS ไว้เรียบร้อยแล้ว โดยอนุญาต Origin `http://localhost:3000` (Docker Nginx) และ `http://localhost:5173` (Vite Dev) พร้อม Header `Authorization`, `Content-Type`, `Idempotency-Key`, `X-Request-Id` และ Expose `X-Request-Id`

---

## 3. วิธีรันใช้งาน

### แบบที่ 1: รันบน Docker (แนะนำ)

ตรวจสอบว่า Backend (`event-ticketing-platform`) กำลังรันอยู่ที่พอร์ต `8081`–`8084` แล้วรัน:

```bash
cd event-ticketing-web
docker compose up -d --build
```

เปิดใช้งานได้ที่: **http://localhost:3000**

ปิด Container:

```bash
docker compose down
```

### แบบที่ 2: รันแบบ Local Development (Vite HMR)

```bash
cd event-ticketing-web
cp .env.example .env
npm install
npm run dev
```

เปิดใช้งานได้ที่: **http://localhost:5173**

---

## 4. ฟีเจอร์หลักสำหรับทดสอบร่วมกับหลังบ้าน

1. **งานอีเวนต์ & โซนที่นั่ง (`/`, `/events/:eventId`)**: ค้นหา/กรองอีเวนต์, สร้างอีเวนต์ใหม่ และดูจำนวนที่นั่งคงเหลือ (`remaining / capacity`) แบบ Real-time
2. **ทดสอบ Locking ครบ 3 โหมด**:
   - **Atomic SQL**: `POST /api/v1/bookings/atomic`
   - **Pessimistic Locking**: `POST /api/v1/bookings/pessimistic` (เลือกหลายโซนพร้อมกันได้ หลังบ้านเรียง `zoneId` กัน Deadlock)
   - **Optimistic Locking Demo**: อัปเดตสถานะ `PATCH /api/v1/bookings/{id}/status` (`@Version` + `@Retryable` นอก `@Transactional`)
3. **ป้องกันการกดจองซ้ำ (`Idempotency-Key`)**: สร้าง UUID ต่อรายการสั่งซื้อ ปิดปุ่มระหว่างรอ Response และมีปุ่ม **"ทดสอบยิงซ้ำด้วย Idempotency-Key เดิม"** เพื่อพิสูจน์ว่าโควตาไม่ถูกหักซ้ำ
4. **Anti-IDOR & JWT Switcher**: คลิกปุ่ม **เข้าสู่ระบบ / ขอ JWT Token** เพื่อสลับ `user-1` / `user-2` / `organizer-1` ได้ใน 1 คลิก พร้อมเครื่องมือทดสอบ IDOR ในหน้า **การจองของฉัน (`/my-bookings`)**
5. **Request Tracing (`X-Request-Id` → Spring Boot `MDC`)**: แนบ `X-Request-Id` อัตโนมัติทุก Request พร้อมแถบคัดลอกด้านล่างและตารางประวัติในหน้า **สถานะระบบ (`/system-status`)**
