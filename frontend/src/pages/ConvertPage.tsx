import { useMutation } from "@tanstack/react-query";
import { Download, Loader2, Wand2 } from "lucide-react";
import { useState } from "react";
import { convertHtml } from "../api/documents";
import { saveDownloadedFile } from "../api/client";
import type { TargetFormat } from "../api/types";
import { Button, Card, PageHeader, Select, Textarea } from "../components/ui";
import { toast } from "sonner";

const template = `<html>
  <body>
    <h1>DocFlow demo</h1>
    <p>Документ для конвертации в PDF, DOCX или XLSX.</p>
    <table>
      <tr><th>Позиция</th><th>Сумма</th></tr>
      <tr><td>Услуга OCR</td><td>1000</td></tr>
    </table>
  </body>
</html>`;

export function ConvertPage() {
  const [htmlContent, setHtmlContent] = useState(template);
  const [targetFormat, setTargetFormat] = useState<TargetFormat>("PDF");

  const convertMutation = useMutation({
    mutationFn: () => convertHtml({ htmlContent, targetFormat }),
    onSuccess: (file) => {
      saveDownloadedFile(file);
      toast.success(`Файл ${file.fileName} создан`);
    },
    onError: (error) => toast.error(error instanceof Error ? error.message : "Ошибка конвертации")
  });

  return (
    <>
      <PageHeader
        title="Конвертация HTML"
        description="Создайте HTML-документ и скачайте результат в PDF, DOCX или XLSX через backend endpoint /api/documents/convert."
      />

      <div className="grid gap-6 xl:grid-cols-[1fr_1fr]">
        <Card className="p-5">
          <div className="mb-4 flex items-center justify-between">
            <h2 className="text-lg font-black text-slate-950">HTML исходник</h2>
            <Button variant="ghost" onClick={() => setHtmlContent(template)}>
              <Wand2 size={16} />
              Шаблон
            </Button>
          </div>
          <Textarea value={htmlContent} onChange={(event) => setHtmlContent(event.target.value)} className="min-h-[460px] font-mono" />
        </Card>

        <Card className="p-5">
          <div className="mb-4 flex items-center justify-between gap-3">
            <h2 className="text-lg font-black text-slate-950">Preview и экспорт</h2>
            <div className="w-36">
              <Select value={targetFormat} onChange={(event) => setTargetFormat(event.target.value as TargetFormat)}>
                <option value="PDF">PDF</option>
                <option value="DOCX">DOCX</option>
                <option value="XLSX">XLSX</option>
              </Select>
            </div>
          </div>

          <div className="html-preview min-h-[360px] overflow-auto rounded-2xl border border-border bg-white p-5">
            <div dangerouslySetInnerHTML={{ __html: htmlContent }} />
          </div>

          <div className="mt-5 flex justify-end">
            <Button onClick={() => convertMutation.mutate()} disabled={convertMutation.isPending || !htmlContent.trim()}>
              {convertMutation.isPending ? <Loader2 className="animate-spin" size={18} /> : <Download size={18} />}
              Скачать {targetFormat}
            </Button>
          </div>
        </Card>
      </div>
    </>
  );
}
