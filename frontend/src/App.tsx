import { BrowserRouter, Navigate, Route, Routes } from "react-router-dom";
import { AppShell } from "./components/AppShell";
import { ConvertPage } from "./pages/ConvertPage";
import { DashboardPage } from "./pages/DashboardPage";
import { DocumentDetailsPage } from "./pages/DocumentDetailsPage";
import { DocumentsPage } from "./pages/DocumentsPage";
import { SignPage } from "./pages/SignPage";
import { UploadPage } from "./pages/UploadPage";

export default function App() {
  return (
    <BrowserRouter>
      <Routes>
        <Route element={<AppShell />}>
          <Route index element={<DashboardPage />} />
          <Route path="documents" element={<DocumentsPage />} />
          <Route path="documents/:id" element={<DocumentDetailsPage />} />
          <Route path="documents/:id/sign" element={<SignPage />} />
          <Route path="upload" element={<UploadPage />} />
          <Route path="convert" element={<ConvertPage />} />
          <Route path="*" element={<Navigate to="/" replace />} />
        </Route>
      </Routes>
    </BrowserRouter>
  );
}
