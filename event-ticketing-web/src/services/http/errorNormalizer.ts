import axios from 'axios';
import type { ApiErrorResponse, NormalizedApiError } from '../../types/apiError';

export function normalizeApiError(error: unknown): NormalizedApiError {
  if (axios.isCancel(error)) {
    return {
      status: 0,
      title: 'ยกเลิกคำขอ',
      message: 'คำขอถูกยกเลิกระหว่างเปลี่ยนหน้า',
      isCanceled: true,
    };
  }

  if (axios.isAxiosError(error)) {
    const status = error.response?.status ?? 0;
    const data = error.response?.data as Partial<ApiErrorResponse> | undefined;
    const responseReqId =
      data?.requestId ??
      (error.response?.headers?.['x-request-id'] as string | undefined) ??
      (error.config?.headers?.['X-Request-Id'] as string | undefined) ??
      null;
    const backendMessage = data?.message;

    if (!error.response) {
      return {
        status: 0,
        title: 'เชื่อมต่อเซิร์ฟเวอร์ไม่ได้',
        message: 'ไม่สามารถติดต่อ Microservice ปลายทางได้ กรุณาตรวจสอบว่า Docker/Backend รันอยู่และเปิด CORS แล้ว',
        detail: error.message,
        requestId: responseReqId,
      };
    }

    switch (status) {
      case 400:
        return {
          status,
          title: 'ข้อมูลคำขอไม่ถูกต้อง (400 Bad Request)',
          message: backendMessage || 'กรุณาตรวจสอบข้อมูลที่กรอกหรือรูปแบบ Idempotency-Key (UUID)',
          requestId: responseReqId,
          fieldErrors: data?.fieldErrors ?? null,
        };
      case 401:
        return {
          status,
          title: 'ยังไม่ได้ยืนยันตัวตน (401 Unauthorized)',
          message: 'กรุณากดปุ่ม "เข้าสู่ระบบ / สลับ Token" เพื่อขอ JWT Bearer Token ก่อนทำรายการ',
          detail: backendMessage,
          requestId: responseReqId,
        };
      case 403:
        return {
          status,
          title: 'ไม่มีสิทธิ์เข้าถึงข้อมูลนี้ (403 Forbidden — Anti-IDOR)',
          message: 'ระบบปฏิเสธคำขอเพราะข้อมูลนี้ไม่ได้เป็นของผู้ใช้ใน JWT Token ปัจจุบัน',
          detail: backendMessage,
          requestId: responseReqId,
        };
      case 404:
        return {
          status,
          title: 'ไม่พบข้อมูลที่ต้องการ (404 Not Found)',
          message: backendMessage || 'ไม่พบรายการที่ระบุในระบบ',
          requestId: responseReqId,
        };
      case 409:
        return {
          status,
          title: 'เกิดข้อขัดแย้งของข้อมูล (409 Conflict)',
          message:
            backendMessage ||
            'โควตาที่นั่งไม่เพียงพอ, เกิด Optimistic Lock Conflict หรือ Idempotency-Key ซ้ำกับผู้ใช้อื่น',
          requestId: responseReqId,
        };
      default:
        return {
          status,
          title: `เกิดข้อผิดพลาดจากระบบหลังบ้าน (${status})`,
          message: backendMessage || 'ระบบหลังบ้านไม่สามารถประมวลผลได้ชั่วคราว กรุณานำ Request ID ไปตรวจสอบใน Log',
          requestId: responseReqId,
        };
    }
  }

  return {
    status: 500,
    title: 'เกิดข้อผิดพลาดที่ไม่คาดคิด',
    message: error instanceof Error ? error.message : 'Unknown error',
  };
}
