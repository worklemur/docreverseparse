import { useQuery } from "@tanstack/react-query";
import { FilePlus2, Search } from "lucide-react";
import { useMemo, useState } from "react";
import { Link } from "react-router-dom";
import { downloadOriginal, listDocuments } from "../api/documents";
import { saveDownloadedFile } from "../api/client";
import { DocumentTable } from "../components/DocumentTable";
import { EmptyState, ErrorState, LoadingState } from "../components/States";
import { Button, Card, Input, PageHeader, Select } from "../components/ui";
import { toast } from "sonner";

export function DocumentsPage() {
  const [search, setSearch] = useState("");
  const [format, setFormat] = useState("ALL");
  const [status, setStatus] = useState("ALL");
  const documentsQuery = useQuery({ queryKey: ["documents"], queryFn: listDocuments });

  const documents = documentsQuery.data ?? [];
  const filtered = useMemo(
    () =>
      documents.filter((document) => {
        const matchesSearch = document.fileName.toLowerCase().includes(search.toLowerCase());
        const matchesFormat = format === "ALL" || document.originalFormat === format;
        const matchesStatus = status === "ALL" || document.status === status;
        return matchesSearch && matchesFormat && matchesStatus;
      }),
    [documents, format, search, status]
  );

  async function handleDownload(id: string) {
    try {
      saveDownloadedFile(await downloadOriginal(id));
    } catch (error) {
      toast.error(error instanceof Error ? error.message : "Не удалось скачать файл");
    }
  }

  if (documentsQuery.isLoading) {
    return <LoadingState />;
  }

  if (documentsQuery.isError) {
    return <ErrorState message={documentsQuery.error.message} />;
  }

  return (
    <>
      <PageHeader
        title="Документы"
        description="Список загруженных файлов с быстрым доступом к preview, OCR-тексту, скачиванию и подписи PDF."
        action={
          <Link to="/upload">
            <Button>
              <FilePlus2 size={18} />
              Загрузить
            </Button>
          </Link>
        }
      />

      <Card className="mb-5 grid gap-3 p-4 md:grid-cols-[1fr_180px_200px]">
        <label className="relative">
          <Search className="absolute left-3 top-2.5 text-muted-foreground" size={17} />
          <Input className="pl-10" placeholder="Поиск по имени файла" value={search} onChange={(event) => setSearch(event.target.value)} />
        </label>
        <Select value={format} onChange={(event) => setFormat(event.target.value)}>
          <option value="ALL">Все форматы</option>
          <option value="PDF">PDF</option>
          <option value="DOCX">DOCX</option>
          <option value="XLSX">XLSX</option>
          <option value="HTML">HTML</option>
        </Select>
        <Select value={status} onChange={(event) => setStatus(event.target.value)}>
          <option value="ALL">Все статусы</option>
          <option value="UPLOADED">Загружен</option>
          <option value="OCR_PROCESSED">OCR готов</option>
          <option value="CONVERTED">Конвертирован</option>
          <option value="SIGNED">Подписан</option>
        </Select>
      </Card>

      {documents.length === 0 ? (
        <EmptyState title="Нет документов" description="Загрузите первый документ, чтобы увидеть его в таблице." />
      ) : filtered.length === 0 ? (
        <EmptyState title="Ничего не найдено" description="Попробуйте изменить поиск или фильтры." />
      ) : (
        <DocumentTable documents={filtered} onDownload={handleDownload} />
      )}
    </>
  );
}
