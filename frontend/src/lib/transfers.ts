export type TransferStatus = "PENDING" | "PAID" | "FAILED" | "CANCELLED";

export type Transfer = {
  id: number;
  customerId: number;
  customerName: string;
  recipientId: number;
  recipientName: string;
  amount: number;
  fee: number;
  total: number;
  status: TransferStatus;
  createdAt: string;
};

export type ApiFailure = {
  ok: false;
  status: number;
  message: string;
};

export type ApiSuccess<T> = {
  ok: true;
  data: T;
};

async function request<T>(path: string, init?: RequestInit): Promise<ApiSuccess<T> | ApiFailure> {
  let response: Response;
  try {
    response = await fetch(`/wiremit-api${path}`, {
      ...init,
      headers: {
        Accept: "application/json",
        ...(init?.body ? { "Content-Type": "application/json" } : {}),
        ...init?.headers,
      },
    });
  } catch {
    return {
      ok: false,
      status: 0,
      message: "The API is not reachable. Start it with docker compose, then refresh.",
    };
  }

  if (!response.ok) {
    let message = "The request failed.";
    try {
      const body = (await response.json()) as { message?: string };
      if (body.message) {
        message = body.message;
      }
    } catch {
      message = response.statusText || message;
    }
    return { ok: false, status: response.status, message };
  }

  if (response.status === 204) {
    return { ok: true, data: undefined as T };
  }

  return { ok: true, data: (await response.json()) as T };
}

export function listAllTransfers() {
  return request<Transfer[]>("/transfers");
}

export function getTransfer(id: number) {
  return request<Transfer>(`/transfers/${id}`);
}

export function listTransfers(customerId: number, status: string) {
  const query = status ? `?status=${encodeURIComponent(status)}` : "";
  return request<Transfer[]>(`/customers/${customerId}/transfers${query}`);
}

export function createTransfer(
  body: { customerId: number; recipientId: number; amount: number },
  idempotencyKey: string,
) {
  return request<Transfer>("/transfers", {
    method: "POST",
    body: JSON.stringify(body),
    headers: { "Idempotency-Key": idempotencyKey },
  });
}

export function cancelTransfer(id: number) {
  return request<Transfer>(`/transfers/${id}/cancel`, { method: "PATCH" });
}

export function markTransferPaid(id: number) {
  return request<Transfer>(`/transfers/${id}/pay`, { method: "PATCH" });
}

export function markTransferFailed(id: number) {
  return request<Transfer>(`/transfers/${id}/fail`, { method: "PATCH" });
}

export function checkHealth() {
  return request<{ status: string }>("/health");
}

export function previewFee(amount: number) {
  const scaled = Math.round(amount * 0.03 * 100) / 100;
  return Math.max(scaled, 2);
}

export function money(value: number) {
  return new Intl.NumberFormat("en-US", {
    style: "currency",
    currency: "USD",
  }).format(value);
}

export function when(value: string) {
  return new Intl.DateTimeFormat("en-GB", {
    dateStyle: "medium",
    timeStyle: "short",
    timeZone: "UTC",
  }).format(new Date(value));
}
