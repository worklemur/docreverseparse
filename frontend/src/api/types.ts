export type DocumentFormat = "DOCX" | "PDF" | "XLSX" | "HTML";
export type DocumentStatus = "UPLOADED" | "OCR_PROCESSED" | "CONVERTED" | "SIGNED";
export type TargetFormat = "PDF" | "DOCX" | "XLSX";

export interface DocumentResponse {
  id: string;
  fileName: string;
  originalFormat: DocumentFormat;
  status: DocumentStatus;
  ocrProcessed: boolean;
  createdAt: string;
  updatedAt: string;
}

export interface UploadResponse {
  id: string;
  fileName: string;
  format: DocumentFormat;
  status: DocumentStatus;
  message: string;
}

export interface ConvertRequest {
  htmlContent: string;
  targetFormat: TargetFormat;
}

export interface ErrorResponse {
  timestamp: string;
  status: number;
  error: string;
  message: string;
  path: string;
}

export interface DownloadedFile {
  blob: Blob;
  fileName: string;
}
