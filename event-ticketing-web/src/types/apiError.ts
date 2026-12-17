export interface ApiErrorResponse {
  timestamp?: string;
  status: number;
  error: string;
  message: string;
  path?: string;
  requestId?: string | null;
  fieldErrors?: Record<string, string> | null;
}

export interface NormalizedApiError {
  status: number;
  title: string;
  message: string;
  detail?: string;
  requestId?: string | null;
  fieldErrors?: Record<string, string> | null;
  isCanceled?: boolean;
}
