import { useMutation, useQuery } from "@tanstack/react-query";
import { Download, Loader2 } from "lucide-react";
import { useState } from "react";
import { Link, useParams } from "react-router-dom";
import { getDocument, signDocument } from "../api/documents";
import { saveDownloadedFile } from "../api/client";
import { FormatBadge, StatusBadge } from "../components/Badges";
import { ErrorState, LoadingState } from "../components/States";
import { Button, Card, Input, PageHeader } from "../components/ui";
import { toast } from "sonner";

export function SignPage() {
  const { id } = useParams<{ id: string }>();
  const [signatureImage, setSignatureImage] = useState<File | null>(null);
  const [password, setPassword] = useState("changeit");

  const documentQuery = useQuery({
    queryKey: ["documents", id],
    queryFn: () => getDocument(id!),
    enabled: Boolean(id)
  });

  const signMutation = useMutation({
    mutationFn: () => signDocument(id!, signatureImage!, password),
    onSuccess: (file) => {
      saveDownloadedFile(file);
      toast.success("PDF подписан и скачан");
    },
    onError: (error) => toast.error(error instanceof Error ? error.message : "Не удалось подписать PDF")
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
  const isPdf = document.originalFormat === "PDF";

  function submit() {
    if (!signatureImage) {
      toast.error("Загрузите PNG-изображение подписи");
      return;
    }
    signMutation.mutate();
  }

  return (
    <>
      <PageHeader
        title="Подпись PDF"
        description="Наложение видимой PNG-подписи и цифровой подписи самоподписанным сертификатом backend."
      />

      <div className="grid gap-6 xl:grid-cols-[420px_1fr]">
        <Card className="p-5">
          <h2 className="text-lg font-black text-slate-950">{document.fileName}</h2>
          <div className="mt-4 flex flex-wrap gap-2">
            <FormatBadge format={document.originalFormat} />
            <StatusBadge status={document.status} />
          </div>
          {!isPdf ? (
            <div className="mt-5 rounded-2xl border border-amber-200 bg-amber-50 p-4 text-sm text-amber-800">
              Backend подписывает только PDF. Для DOCX/XLSX/HTML сначала используйте страницу конвертации в PDF.
            </div>
          ) : null}
          <Link to={`/documents/${document.id}`} className="mt-5 inline-block text-sm font-bold text-blue-700">
            Вернуться к документу
          </Link>
        </Card>

        <Card className="p-5">
          <div className="grid gap-5">
            <label>
              <div className="mb-2 text-sm font-bold text-slate-900">PNG подпись</div>
              <Input type="file" accept="image/png" disabled={!isPdf} onChange={(event) => setSignatureImage(event.target.files?.[0] ?? null)} />
            </label>
            <label>
              <div className="mb-2 text-sm font-bold text-slate-900">Пароль</div>
              <Input value={password} disabled={!isPdf} onChange={(event) => setPassword(event.target.value)} />
              <p className="mt-2 text-xs text-muted-foreground">
                Поле отправляется в backend для совместимости с ТЗ. Сертификат генерируется в коде.
              </p>
            </label>
          </div>

          {signatureImage ? (
            <div className="mt-5 rounded-2xl border border-border bg-slate-50 p-4">
              <div className="text-sm font-bold text-slate-950">{signatureImage.name}</div>
            </div>
          ) : null}

          <div className="mt-6 flex justify-end">
            <Button onClick={submit} disabled={!isPdf || signMutation.isPending}>
              {signMutation.isPending ? <Loader2 className="animate-spin" size={18} /> : <Download size={18} />}
              Скачать подписанный PDF
            </Button>
          </div>
        </Card>
      </div>
    </>
  );
}
