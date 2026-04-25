import { requestBlob, requestJson, requestText } from "./client";
import type { ConvertRequest, DocumentResponse, DownloadedFile, UploadResponse } from "./types";

const baseUrl = "/api/documents";

export function listDocuments() {
  return requestJson<DocumentResponse[]>(baseUrl);
}

export function getDocument(id: string) {
  return requestJson<DocumentResponse>(`${baseUrl}/${id}`);
}

export function uploadDocument(file: File) {
  const formData = new FormData();
  formData.append("file", file);
  return requestJson<UploadResponse>(`${baseUrl}/upload`, {
    method: "POST",
    body: formData
  });
}

export function downloadOriginal(id: string): Promise<DownloadedFile> {
  return requestBlob(`${baseUrl}/${id}/download`, undefined, "original.bin");
}

export function getDocumentHtml(id: string) {
  return requestText(`${baseUrl}/${id}/html`);
}

export function getOcrText(id: string) {
  return requestText(`${baseUrl}/${id}/ocr-text`);
}

export function convertHtml(request: ConvertRequest): Promise<DownloadedFile> {
  const fallbackName = `converted.${request.targetFormat.toLowerCase()}`;
  return requestBlob(
    `${baseUrl}/convert`,
    {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(request)
    },
    fallbackName
  );
}

export function signDocument(id: string, signatureImage: File, password?: string): Promise<DownloadedFile> {
  const formData = new FormData();
  formData.append("signatureImage", signatureImage);
  if (password) {
    formData.append("password", password);
  }
  return requestBlob(
    `${baseUrl}/${id}/sign`,
    {
      method: "POST",
      body: formData
    },
    "signed.pdf"
  );
}
