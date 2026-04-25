import { Badge } from "./ui";

const formatStyles: Record<string, string> = {
  PDF: "border-red-200 bg-red-50 text-red-700",
  DOCX: "border-blue-200 bg-blue-50 text-blue-700",
  XLSX: "border-emerald-200 bg-emerald-50 text-emerald-700",
  HTML: "border-amber-200 bg-amber-50 text-amber-700"
};

const statusLabels: Record<string, string> = {
  UPLOADED: "Загружен",
  OCR_PROCESSED: "OCR готов",
  CONVERTED: "Конвертирован",
  SIGNED: "Подписан"
};

const statusStyles: Record<string, string> = {
  UPLOADED: "border-slate-200 bg-slate-50 text-slate-700",
  OCR_PROCESSED: "border-violet-200 bg-violet-50 text-violet-700",
  CONVERTED: "border-blue-200 bg-blue-50 text-blue-700",
  SIGNED: "border-emerald-200 bg-emerald-50 text-emerald-700"
};

export function FormatBadge({ format }: { format: string }) {
  return <Badge className={formatStyles[format] ?? ""}>{format}</Badge>;
}

export function StatusBadge({ status }: { status: string }) {
  return <Badge className={statusStyles[status] ?? ""}>{statusLabels[status] ?? status}</Badge>;
}
