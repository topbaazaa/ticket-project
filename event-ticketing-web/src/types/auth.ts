export interface DevTokenRequest {
  userId: string;
  role: string;
}

export interface DevTokenResponse {
  tokenType: string;
  accessToken: string;
  userId: string;
  role: string;
  expiresInSeconds: number;
}

export interface AuthSession {
  accessToken: string;
  userId: string;
  role: string;
}
