import { useMutation, useQueryClient } from "@tanstack/react-query";
import { FileUp, Loader2 } from "lucide-react";
import { useState } from "react";
import { useNavigate } from "react-router-dom";
import { uploadDocument } from "../api/documents";
import { Button, Card, PageHeader } from "../components/ui";
import { formatBytes } from "../lib/utils";
import { toast } from "sonner";

const accept = ".pdf,.docx,.xlsx,.html,.htm";

export function UploadPage() {
  const [file, setFile] = useState<File | null>(null);
  const navigate = useNavigate();
  const queryClient = useQueryClient();

  const uploadMutation = useMutation({
    mutationFn: uploadDocument,
    onSuccess: async (response) => {
      await queryClient.invalidateQueries({ queryKey: ["documents"] });
      toast.success(response.message);
      navigate(`/documents/${response.id}`);
    },
    onError: (error) => toast.error(error instanceof Error ? error.message : "Ошибка загрузки")
  });

  function submit() {
    if (!file) {
      toast.error("Выберите файл для загрузки");
      return;
    }
    uploadMutation.mutate(file);
  }

  return (
    <>
      <PageHeader
        title="Загрузка документа"
        description="Поддерживаются PDF, DOCX, XLSX и HTML. PDF без текстового слоя будет распознан через OCR."
      />

      <Card className="mx-auto max-w-3xl p-6">
        <label
          className="flex min-h-72 cursor-pointer flex-col items-center justify-center rounded-3xl border-2 border-dashed border-blue-200 bg-blue-50/60 p-8 text-center transition hover:border-blue-400 hover:bg-blue-50"
          onDragOver={(event) => event.preventDefault()}
          onDrop={(event) => {
            event.preventDefault();
            setFile(event.dataTransfer.files?.[0] ?? null);
          }}
        >
          <input
            type="file"
            accept={accept}
            className="hidden"
            onChange={(event) => setFile(event.target.files?.[0] ?? null)}
          />
          <div className="mb-4 flex h-16 w-16 items-center justify-center rounded-3xl bg-white text-blue-700 shadow-soft">
            <FileUp size={30} />
          </div>
          <div className="text-xl font-black text-slate-950">Перетащите файл сюда</div>
          <div className="mt-2 text-sm text-muted-foreground">или нажмите, чтобы выбрать документ на диске</div>
          <div className="mt-4 text-xs font-semibold uppercase tracking-wide text-blue-700">PDF, DOCX, XLSX, HTML до 20MB</div>
        </label>

        {file ? (
          <div className="mt-5 rounded-2xl border border-border bg-slate-50 p-4">
            <div className="font-bold text-slate-950">{file.name}</div>
            <div className="mt-1 text-sm text-muted-foreground">{formatBytes(file.size)}</div>
          </div>
        ) : null}

        <div className="mt-6 flex justify-end">
          <Button onClick={submit} disabled={uploadMutation.isPending}>
            {uploadMutation.isPending ? <Loader2 className="animate-spin" size={18} /> : <FileUp size={18} />}
            Загрузить и обработать
          </Button>
        </div>
      </Card>
    </>
  );
}
