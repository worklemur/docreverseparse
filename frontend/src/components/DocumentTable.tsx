import { Download, Eye, PenLine } from "lucide-react";
import { Link } from "react-router-dom";
import type { DocumentResponse } from "../api/types";
import { formatDate } from "../lib/utils";
import { FormatBadge, StatusBadge } from "./Badges";
import { Button, Card } from "./ui";

export function DocumentTable({
  documents,
  onDownload
}: {
  documents: DocumentResponse[];
  onDownload: (id: string) => void;
}) {
  return (
    <Card className="overflow-hidden">
      <div className="overflow-x-auto">
        <table className="w-full min-w-[860px] text-left text-sm">
          <thead className="bg-slate-50 text-xs uppercase tracking-wide text-muted-foreground">
            <tr>
              <th className="px-5 py-4">Документ</th>
              <th className="px-5 py-4">Формат</th>
              <th className="px-5 py-4">Статус</th>
              <th className="px-5 py-4">OCR</th>
              <th className="px-5 py-4">Дата</th>
              <th className="px-5 py-4 text-right">Действия</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-border">
            {documents.map((document) => (
              <tr key={document.id} className="bg-white hover:bg-slate-50/70">
                <td className="px-5 py-4">
                  <div className="font-bold text-slate-950">{document.fileName}</div>
                  <div className="mt-1 font-mono text-xs text-muted-foreground">{document.id}</div>
                </td>
                <td className="px-5 py-4">
                  <FormatBadge format={document.originalFormat} />
                </td>
                <td className="px-5 py-4">
                  <StatusBadge status={document.status} />
                </td>
                <td className="px-5 py-4 text-muted-foreground">{document.ocrProcessed ? "Да" : "Нет"}</td>
                <td className="px-5 py-4 text-muted-foreground">{formatDate(document.createdAt)}</td>
                <td className="px-5 py-4">
                  <div className="flex justify-end gap-2">
                    <Link to={`/documents/${document.id}`}>
                      <Button variant="secondary" className="px-3">
                        <Eye size={16} />
                      </Button>
                    </Link>
                    {document.originalFormat === "PDF" ? (
                      <Link to={`/documents/${document.id}/sign`}>
                        <Button variant="secondary" className="px-3">
                          <PenLine size={16} />
                        </Button>
                      </Link>
                    ) : null}
                    <Button variant="ghost" className="px-3" onClick={() => onDownload(document.id)}>
                      <Download size={16} />
                    </Button>
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </Card>
  );
}
