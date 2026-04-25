import { AlertCircle, Loader2 } from "lucide-react";
import { Card } from "./ui";

export function LoadingState({ label = "Загрузка данных..." }: { label?: string }) {
  return (
    <Card className="flex items-center gap-3 p-6 text-sm text-muted-foreground">
      <Loader2 className="animate-spin text-blue-600" size={18} />
      {label}
    </Card>
  );
}

export function ErrorState({ message }: { message: string }) {
  return (
    <Card className="flex items-start gap-3 border-red-100 bg-red-50 p-6 text-sm text-red-700">
      <AlertCircle size={18} />
      <div>
        <div className="font-bold">Не удалось выполнить действие</div>
        <div className="mt-1">{message}</div>
      </div>
    </Card>
  );
}

export function EmptyState({
  title,
  description,
  action
}: {
  title: string;
  description: string;
  action?: React.ReactNode;
}) {
  return (
    <Card className="flex flex-col items-center justify-center p-10 text-center">
      <div className="mb-3 rounded-2xl bg-blue-50 px-4 py-3 text-2xl">DOC</div>
      <h3 className="text-lg font-black text-slate-950">{title}</h3>
      <p className="mt-2 max-w-md text-sm text-muted-foreground">{description}</p>
      {action ? <div className="mt-5">{action}</div> : null}
    </Card>
  );
}
