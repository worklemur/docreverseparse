import {
  BarChart3,
  FilePlus2,
  Files,
  Github,
  LayoutDashboard,
  PenLine,
  RefreshCw
} from "lucide-react";
import { NavLink, Outlet } from "react-router-dom";
import { cn } from "../lib/utils";

const navItems = [
  { to: "/", label: "Дашборд", icon: LayoutDashboard },
  { to: "/documents", label: "Документы", icon: Files },
  { to: "/upload", label: "Загрузка", icon: FilePlus2 },
  { to: "/convert", label: "Конвертация", icon: RefreshCw }
];

export function AppShell() {
  return (
    <div className="min-h-screen lg:grid lg:grid-cols-[280px_1fr]">
      <aside className="border-r border-border bg-white/80 backdrop-blur">
        <div className="flex h-full flex-col p-5">
          <div className="mb-8 flex items-center gap-3">
            <div className="flex h-11 w-11 items-center justify-center rounded-2xl bg-blue-600 text-white shadow-lg shadow-blue-200">
              <PenLine size={22} />
            </div>
            <div>
              <div className="text-lg font-black text-slate-950">DocFlow</div>
              <div className="text-xs text-muted-foreground">OCR и документы</div>
            </div>
          </div>

          <nav className="grid gap-2">
            {navItems.map((item) => (
              <NavLink
                key={item.to}
                to={item.to}
                end={item.to === "/"}
                className={({ isActive }) =>
                  cn(
                    "flex items-center gap-3 rounded-2xl px-4 py-3 text-sm font-semibold text-slate-600 transition hover:bg-slate-100 hover:text-slate-950",
                    isActive && "bg-blue-50 text-blue-700 ring-1 ring-blue-100"
                  )
                }
              >
                <item.icon size={18} />
                {item.label}
              </NavLink>
            ))}
          </nav>

          <div className="mt-auto rounded-2xl border border-border bg-slate-50 p-4">
            <div className="mb-2 flex items-center gap-2 text-sm font-bold text-slate-900">
              <BarChart3 size={16} />
              Backend
            </div>
            <p className="text-xs leading-5 text-muted-foreground">
              Все действия идут в текущий Spring Boot API. Swagger остается доступен отдельно.
            </p>
            <a
              href="/swagger-ui.html"
              className="mt-3 inline-flex items-center gap-2 text-xs font-bold text-blue-700 hover:text-blue-800"
            >
              <Github size={14} />
              Открыть Swagger
            </a>
          </div>
        </div>
      </aside>

      <main className="min-w-0">
        <header className="sticky top-0 z-20 border-b border-border bg-white/75 px-5 py-4 backdrop-blur lg:px-8">
          <div className="flex items-center justify-between gap-3">
            <div>
              <div className="text-sm font-semibold text-slate-950">Мини-система ЭДО</div>
              <div className="text-xs text-muted-foreground">Загрузка, OCR, конвертация и подпись PDF</div>
            </div>
            <a
              href="/api/documents"
              className="rounded-xl border border-border bg-white px-3 py-2 text-xs font-bold text-slate-700 hover:bg-slate-50"
            >
              API status
            </a>
          </div>
        </header>
        <div className="p-5 lg:p-8">
          <Outlet />
        </div>
      </main>
    </div>
  );
}
