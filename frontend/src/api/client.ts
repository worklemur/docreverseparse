import type { DownloadedFile, ErrorResponse } from "./types";

export class ApiError extends Error {
  status: number;
  details?: ErrorResponse;

  constructor(message: string, status: number, details?: ErrorResponse) {
    super(message);
    this.status = status;
    this.details = details;
  }
}

export async function requestJson<T>(url: string, init?: RequestInit): Promise<T> {
  const response = await fetch(url, {
    headers: {
      Accept: "application/json",
      ...(init?.body instanceof FormData ? {} : { "Content-Type": "application/json" }),
      ...init?.headers
    },
    ...init
  });

  if (!response.ok) {
    throw await toApiError(response);
  }

  return response.json() as Promise<T>;
}

export async function requestText(url: string): Promise<string> {
  const response = await fetch(url, { headers: { Accept: "text/plain, text/html" } });
  if (!response.ok) {
    throw await toApiError(response);
  }
  return response.text();
}

export async function requestBlob(url: string, init?: RequestInit, fallbackName = "download.bin"): Promise<DownloadedFile> {
  const response = await fetch(url, init);
  if (!response.ok) {
    throw await toApiError(response);
  }

  return {
    blob: await response.blob(),
    fileName: extractFileName(response.headers.get("Content-Disposition")) ?? fallbackName
  };
}

export function saveDownloadedFile(file: DownloadedFile) {
  const url = URL.createObjectURL(file.blob);
  const link = document.createElement("a");
  link.href = url;
  link.download = file.fileName;
  document.body.appendChild(link);
  link.click();
  link.remove();
  URL.revokeObjectURL(url);
}

async function toApiError(response: Response) {
  const contentType = response.headers.get("Content-Type") ?? "";
  if (contentType.includes("application/json")) {
    const details = (await response.json()) as ErrorResponse;
    return new ApiError(details.message || response.statusText, response.status, details);
  }
  return new ApiError(await response.text(), response.status);
}

function extractFileName(disposition: string | null) {
  if (!disposition) {
    return null;
  }
  const utf8Match = disposition.match(/filename\*=UTF-8''([^;]+)/i);
  if (utf8Match?.[1]) {
    return decodeURIComponent(utf8Match[1]);
  }
  const asciiMatch = disposition.match(/filename="?([^";]+)"?/i);
  return asciiMatch?.[1] ?? null;
}
