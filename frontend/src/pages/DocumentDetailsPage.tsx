import { useMutation, useQuery } from "@tanstack/react-query";
import { Download, ExternalLink, FileText, ScanText } from "lucide-react";
import { useState } from "react";
import { Link, useParams } from "react-router-dom";
import { downloadOriginal, getDocument, getDocumentHtml, getOcrText } from "../api/documents";
import { saveDownloadedFile } from "../api/client";
import { FormatBadge, StatusBadge } from "../components/Badges";
import { ErrorState, LoadingState } from "../components/States";
import { Button, Card, PageHeader } from "../components/ui";
import { formatDate } from "../lib/utils";
import { toast } from "sonner";

type Tab = "preview" | "ocr" | "actions";

export function DocumentDetailsPage() {
  const { id } = useParams<{ id: string }>();
  const [tab, setTab] = useState<Tab>("preview");

  const documentQuery = useQuery({
    queryKey: ["documents", id],
    queryFn: () => getDocument(id!),
    enabled: Boolean(id)
  });
  const htmlQuery = useQuery({
    queryKey: ["documents", id, "html"],
    queryFn: () => getDocumentHtml(id!),
    enabled: Boolean(id) && tab === "preview"
  });
  const ocrQuery = useQuery({
    queryKey: ["documents", id, "ocr"],
    queryFn: () => getOcrText(id!),
    enabled: Boolean(id) && tab === "ocr"
  });
  const downloadMutation = useMutation({
    mutationFn: () => downloadOriginal(id!),
    onSuccess: saveDownloadedFile,
    onError: (error) => toast.error(error instanceof Error ? error.message : "Не удалось скачать файл")
  });

  if (!id) {
    return <ErrorState message="Не передан id документа" />;
  }

  if (documentQuery.isLoading) {
    return <LoadingState />;
  }

  if (documentQuery.isError) {
    return <ErrorState message={documentQuery.error.message} />;
  }

  const document = documentQuery.data!;
  const isRoundTripPreview = htmlQuery.data?.includes('data-docflow-kind="pdf-roundtrip"') ?? false;

  return (
    <>
      <PageHeader
        title={document.fileName}
        description={`ID: ${document.id}`}
        action={
          <Button onClick={() => downloadMutation.mutate()} disabled={downloadMutation.isPending}>
            <Download size={18} />
            Скачать оригинал
          </Button>
        }
      />

      <div className="mb-6 grid gap-4 md:grid-cols-4">
        <InfoCard label="Формат" value={<FormatBadge format={document.originalFormat} />} />
        <InfoCard label="Статус" value={<StatusBadge status={document.status} />} />
        <InfoCard label="Создан" value={formatDate(document.createdAt)} />
        <InfoCard label="Обновлен" value={formatDate(document.updatedAt)} />
      </div>

      <Card className="overflow-hidden">
        <div className="flex flex-wrap border-b border-border bg-slate-50 p-2">
          <TabButton active={tab === "preview"} onClick={() => setTab("preview")} icon={<FileText size={16} />}>
            HTML preview
          </TabButton>
          <TabButton active={tab === "ocr"} onClick={() => setTab("ocr")} icon={<ScanText size={16} />}>
            OCR текст
          </TabButton>
          <TabButton active={tab === "actions"} onClick={() => setTab("actions")} icon={<ExternalLink size={16} />}>
            Действия
          </TabButton>
        </div>

        <div className="p-5">
          {tab === "preview" ? (
            htmlQuery.isLoading ? (
              <LoadingState label="Загружаем HTML preview..." />
            ) : htmlQuery.isError ? (
              <ErrorState message={htmlQuery.error.message} />
            ) : (
              <div className="space-y-3">
                {isRoundTripPreview ? (
                  <div className="rounded-2xl border border-blue-100 bg-blue-50 px-4 py-3 text-sm text-blue-900">
                    <div className="font-bold">Точный PDF preview</div>
                    <div className="mt-1 text-blue-800">
                      Страница построена как визуальный image layer с текстовым слоем поверх. Редактирование текста может
                      изменить совпадение при обратной сборке PDF.
                    </div>
                  </div>
                ) : null}
                <iframe
                  title="HTML preview"
                  className="h-[640px] w-full rounded-2xl border border-border bg-white"
                  sandbox=""
                  srcDoc={htmlQuery.data}
                />
              </div>
            )
          ) : null}

          {tab === "ocr" ? (
            ocrQuery.isLoading ? (
              <LoadingState label="Загружаем OCR текст..." />
            ) : ocrQuery.isError ? (
              <ErrorState message={ocrQuery.error.message} />
            ) : (
              <pre className="min-h-[360px] whitespace-pre-wrap rounded-2xl border border-border bg-slate-950 p-5 text-sm leading-7 text-slate-50">
                {ocrQuery.data?.trim() || "OCR-текст для документа отсутствует."}
              </pre>
            )
          ) : null}

          {tab === "actions" ? (
            <div className="grid gap-3 md:grid-cols-3">
              <Button variant="secondary" onClick={() => downloadMutation.mutate()}>
                <Download size={18} />
                Скачать оригинал
              </Button>
              {document.originalFormat === "PDF" ? (
                <Link to={`/documents/${document.id}/sign`}>
                  <Button className="w-full">Подписать PDF</Button>
                </Link>
              ) : (
                <Button variant="secondary" disabled>
                  Подпись доступна только для PDF
                </Button>
              )}
              <a href="/swagger-ui.html">
                <Button variant="ghost" className="w-full">
                  Открыть Swagger
                </Button>
              </a>
            </div>
          ) : null}
        </div>
      </Card>
    </>
  );
}

function InfoCard({ label, value }: { label: string; value: React.ReactNode }) {
  return (
    <Card className="p-4">
      <div className="text-xs font-semibold uppercase tracking-wide text-muted-foreground">{label}</div>
      <div className="mt-2 text-sm font-bold text-slate-950">{value}</div>
    </Card>
  );
}

function TabButton({
  active,
  children,
  icon,
  onClick
}: {
  active: boolean;
  children: React.ReactNode;
  icon: React.ReactNode;
  onClick: () => void;
}) {
  return (
    <button
      onClick={onClick}
      className={`flex items-center gap-2 rounded-xl px-4 py-2 text-sm font-bold transition ${
        active ? "bg-white text-blue-700 shadow-sm" : "text-slate-600 hover:bg-white/70"
      }`}
    >
      {icon}
      {children}
    </button>
  );
}
