import type {
  AuthResponse, Catalog, Page, Seller, Stats, Stone, StoneFilters, StoneInput, StoneStatus, Suggestion,
} from "./types";

const TOKEN_KEY = "gemstock.token";

export class ApiError extends Error {
  constructor(
    readonly status: number,
    message: string,
    readonly fields: Record<string, string> = {},
  ) {
    super(message);
  }
}

let onUnauthorized: () => void = () => {};

export const tokenStore = {
  get: () => localStorage.getItem(TOKEN_KEY),
  set: (token: string) => localStorage.setItem(TOKEN_KEY, token),
  clear: () => localStorage.removeItem(TOKEN_KEY),
  /** Called when the server says the login is no longer valid. */
  onExpired: (handler: () => void) => {
    onUnauthorized = handler;
  },
};

async function request<T>(path: string, init: RequestInit = {}): Promise<T> {
  const headers = new Headers(init.headers);
  const token = tokenStore.get();
  if (token) headers.set("Authorization", `Bearer ${token}`);
  if (init.body && !(init.body instanceof FormData)) headers.set("Content-Type", "application/json");

  let response: Response;
  try {
    response = await fetch(path, { ...init, headers });
  } catch {
    throw new ApiError(0, "Can't reach the server. Check your internet connection and try again.");
  }
  if (response.status === 401 && token) {
    tokenStore.clear();
    onUnauthorized();
  }
  if (!response.ok) {
    let message = `Something went wrong (error ${response.status}).`;
    let fields: Record<string, string> = {};
    try {
      const body = await response.json();
      if (body?.message) message = body.message;
      if (body?.fields) fields = body.fields;
    } catch {
      // Body was not JSON; keep the generic message.
    }
    if (response.status === 401 && !token) message = message || "Please sign in.";
    throw new ApiError(response.status, message, fields);
  }
  if (response.status === 204) return undefined as T;
  const type = response.headers.get("Content-Type") ?? "";
  return (type.includes("application/json") ? response.json() : response.blob()) as Promise<T>;
}

function query(filters: StoneFilters & { page?: number; size?: number }): string {
  const params = new URLSearchParams();
  for (const [key, value] of Object.entries(filters)) {
    if (value === undefined || value === null || value === "") continue;
    if (Array.isArray(value)) value.forEach((v) => params.append(key, String(v)));
    else params.set(key, String(value));
  }
  const text = params.toString();
  return text ? `?${text}` : "";
}

const json = (body: unknown) => JSON.stringify(body);

export const api = {
  register: (body: { name: string; email: string; password: string; businessName?: string; currency: string }) =>
    request<AuthResponse>("/api/auth/register", { method: "POST", body: json(body) }),
  login: (email: string, password: string) =>
    request<AuthResponse>("/api/auth/login", { method: "POST", body: json({ email, password }) }),
  me: () => request<Seller>("/api/me"),
  updateMe: (body: { name: string; businessName?: string; currency: string }) =>
    request<Seller>("/api/me", { method: "PUT", body: json(body) }),
  changePassword: (currentPassword: string, newPassword: string) =>
    request<void>("/api/me/password", { method: "PUT", body: json({ currentPassword, newPassword }) }),

  catalog: () => request<Catalog>("/api/catalog"),
  features: () => request<{ voice: boolean }>("/api/features"),

  lookup: (code: string) => request<Stone>(`/api/stones/lookup?code=${encodeURIComponent(code)}`),
  suggest: (prefix: string) => request<Suggestion[]>(`/api/stones/suggest?prefix=${encodeURIComponent(prefix)}`),
  nextCode: (gemType: string) =>
    request<{ code: string }>(`/api/stones/next-code?gemType=${encodeURIComponent(gemType)}`),
  stones: (filters: StoneFilters, page = 0, size = 24) =>
    request<Page<Stone>>(`/api/stones${query({ ...filters, page, size })}`),
  stone: (id: number) => request<Stone>(`/api/stones/${id}`),
  createStone: (body: StoneInput) => request<Stone>("/api/stones", { method: "POST", body: json(body) }),
  updateStone: (id: number, body: StoneInput) =>
    request<Stone>(`/api/stones/${id}`, { method: "PUT", body: json(body) }),
  deleteStone: (id: number) => request<void>(`/api/stones/${id}`, { method: "DELETE" }),
  setStatus: (id: number, status: StoneStatus, soldPrice?: string) =>
    request<Stone>(`/api/stones/${id}/status`, {
      method: "PATCH",
      body: json({ status, soldPrice: soldPrice || undefined }),
    }),

  uploadPhoto: (id: number, file: File) => upload(`/api/stones/${id}/photo`, file),
  deletePhoto: (id: number) => request<Stone>(`/api/stones/${id}/photo`, { method: "DELETE" }),
  uploadCertificate: (id: number, file: File) => upload(`/api/stones/${id}/certificate`, file),
  deleteCertificate: (id: number) => request<Stone>(`/api/stones/${id}/certificate`, { method: "DELETE" }),
  photo: (id: number) => request<Blob>(`/api/stones/${id}/photo`),
  certificate: (id: number) => request<Blob>(`/api/stones/${id}/certificate`),
  speech: (id: number) => request<Blob>(`/api/stones/${id}/speech`),
  speechText: (id: number) => request<{ text: string }>(`/api/stones/${id}/speech-text`),
  exportCsv: (filters: StoneFilters) => request<Blob>(`/api/stones/export.csv${query(filters)}`),

  stats: () => request<Stats>("/api/stats"),
};

function upload(path: string, file: File) {
  const form = new FormData();
  form.append("file", file);
  return request<Stone>(path, { method: "POST", body: form });
}
