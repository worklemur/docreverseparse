import { useQuery } from "@tanstack/react-query";
import { FilePlus2, Files, PenLine, ScanText } from "lucide-react";
import { Link } from "react-router-dom";
import { listDocuments } from "../api/documents";
import { FormatBadge } from "../components/Badges";
import { EmptyState, ErrorState, LoadingState } from "../components/States";
import { Button, Card, PageHeader } from "../components/ui";
import { formatDate } from "../lib/utils";

export function DashboardPage() {
  const documentsQuery = useQuery({ queryKey: ["documents"], queryFn: listDocuments });

  if (documentsQuery.isLoading) {
    return <LoadingState />;
  }

  if (documentsQuery.isError) {
    return <ErrorState message={documentsQuery.error.message} />;
  }

  const documents = documentsQuery.data ?? [];
  const stats = {
    total: documents.length,
    ocr: documents.filter((document) => document.ocrProcessed).length,
    signed: documents.filter((document) => document.status === "SIGNED").length,
    pdf: documents.filter((document) => document.originalFormat === "PDF").length
  };
  const recent = documents.slice().sort((a, b) => +new Date(b.createdAt) - +new Date(a.createdAt)).slice(0, 5);

  return (
    <>
      <PageHeader
        title="DocFlow Dashboard"
        description="Единая панель для загрузки документов, OCR, конвертации форматов и подписи PDF."
        action={
          <Link to="/upload">
            <Button>
              <FilePlus2 size={18} />
              Загрузить документ
            </Button>
          </Link>
        }
      />

      <div className="grid gap-4 md:grid-cols-2 xl:grid-cols-4">
        <StatCard title="Всего документов" value={stats.total} icon={<Files />} />
        <StatCard title="PDF документов" value={stats.pdf} icon={<Files />} />
        <StatCard title="OCR обработано" value={stats.ocr} icon={<ScanText />} />
        <StatCard title="Подписано" value={stats.signed} icon={<PenLine />} />
      </div>

      <div className="mt-6 grid gap-6 xl:grid-cols-[1fr_360px]">
        {recent.length === 0 ? (
          <EmptyState
            title="Документы пока не загружены"
            description="Начните с загрузки PDF, DOCX, XLSX или HTML. После обработки документ появится в списке."
            action={
              <Link to="/upload">
                <Button>Перейти к загрузке</Button>
              </Link>
            }
          />
        ) : (
          <Card className="p-5">
            <div className="mb-4 flex items-center justify-between">
              <h2 className="text-lg font-black text-slate-950">Последние документы</h2>
              <Link className="text-sm font-bold text-blue-700" to="/documents">
                Все документы
              </Link>
            </div>
            <div className="grid gap-3">
              {recent.map((document) => (
                <Link
                  key={document.id}
                  to={`/documents/${document.id}`}
                  className="rounded-2xl border border-border bg-white p-4 transition hover:border-blue-200 hover:bg-blue-50/40"
                >
                  <div className="flex items-center justify-between gap-3">
                    <div>
                      <div className="font-bold text-slate-950">{document.fileName}</div>
                      <div className="mt-1 text-xs text-muted-foreground">{formatDate(document.createdAt)}</div>
                    </div>
                    <FormatBadge format={document.originalFormat} />
                  </div>
                </Link>
              ))}
            </div>
          </Card>
        )}

        <Card className="p-5">
          <h2 className="text-lg font-black text-slate-950">Быстрые действия</h2>
          <div className="mt-4 grid gap-3">
            <Link to="/upload">
              <Button variant="secondary" className="w-full justify-start">
                <FilePlus2 size={18} />
                Загрузить файл
              </Button>
            </Link>
            <Link to="/convert">
              <Button variant="secondary" className="w-full justify-start">
                Конвертировать HTML
              </Button>
            </Link>
            <a href="/swagger-ui.html">
              <Button variant="ghost" className="w-full justify-start">
                Открыть Swagger UI
              </Button>
            </a>
          </div>
        </Card>
      </div>
    </>
  );
}

function StatCard({ title, value, icon }: { title: string; value: number; icon: React.ReactNode }) {
  return (
    <Card className="p-5">
      <div className="flex items-center justify-between gap-3">
        <div>
          <div className="text-sm text-muted-foreground">{title}</div>
          <div className="mt-2 text-3xl font-black text-slate-950">{value}</div>
        </div>
        <div className="flex h-12 w-12 items-center justify-center rounded-2xl bg-blue-50 text-blue-700">{icon}</div>
      </div>
    </Card>
  );
}
