import { useState } from 'react';
import { CloudUpload, Download, X } from 'lucide-react';
import { ViewmodelViewport } from './components/ViewmodelViewport';
import { CodeExplorer } from './components/CodeExplorer';
import { MigrationView } from './components/MigrationView';
import { GoogleDriveUploader } from './components/GoogleDriveUploader';

type ActiveTab = 'simulator' | 'code' | 'migration' | 'build';

export default function App() {
  const [activeTab, setActiveTab] = useState<ActiveTab>('simulator');
  const [isDriveModalOpen, setIsDriveModalOpen] = useState(false);

  const navItems: { id: ActiveTab; label: string }[] = [
    { id: 'simulator', label: '3D Симулятор' },
    { id: 'code', label: 'Код 1.8.9' },
    { id: 'migration', label: 'Миграция API' },
    { id: 'build', label: 'Сборка JAR' },
  ];

  return (
    <div className="min-h-screen bg-[#0B1120] text-slate-100 flex flex-col">
      {/* Three-Zone Top Bar Contract */}
      <header className="h-16 border-b border-slate-800/90 bg-[#0B1120] px-6 flex items-center justify-between gap-8 shrink-0 z-30">
        {/* Zone 1: Single-line Brand Wordmark */}
        <a
          href="#simulator"
          onClick={(e) => {
            e.preventDefault();
            setActiveTab('simulator');
          }}
          className="text-base font-bold tracking-tight text-white whitespace-nowrap shrink-0"
        >
          Hold My Items 1.8.9
        </a>

        {/* Zone 2: Clean single-line text navigation links */}
        <nav className="flex items-center gap-6 overflow-x-auto">
          {navItems.map((item) => {
            const active = activeTab === item.id;
            return (
              <button
                key={item.id}
                type="button"
                onClick={() => setActiveTab(item.id)}
                className={`text-sm font-medium transition-colors whitespace-nowrap shrink-0 py-1 border-b-2 cursor-pointer ${
                  active
                    ? 'text-white border-emerald-500'
                    : 'text-slate-400 border-transparent hover:text-slate-200 hover:border-slate-700'
                }`}
              >
                {item.label}
              </button>
            );
          })}
        </nav>

        {/* Zone 3: Primary CTA + Drive action */}
        <div className="flex items-center gap-2.5 shrink-0">
          <button
            type="button"
            onClick={() => setIsDriveModalOpen(true)}
            className="inline-flex items-center gap-2 px-3.5 py-2 rounded-lg border border-slate-700 hover:border-emerald-500/70 text-slate-200 hover:text-white text-xs font-medium transition-colors whitespace-nowrap shrink-0 cursor-pointer"
          >
            <CloudUpload className="w-3.5 h-3.5 text-emerald-400" />
            <span>На Google Диск</span>
          </button>
          <a
            href="/api/download/jar"
            target="_blank"
            rel="noopener noreferrer"
            download="holdmyitems-reforged-1.8.9-2.0.0-1.8.9.jar"
            className="inline-flex items-center gap-2 px-4 py-2 rounded-lg bg-emerald-500 hover:bg-emerald-400 text-slate-950 text-xs font-semibold transition-colors whitespace-nowrap shrink-0"
          >
            <Download className="w-3.5 h-3.5" />
            <span>Скачать .jar (1.8.9)</span>
          </a>
        </div>
      </header>

      {/* Main Content */}
      <main className="flex-1">
        {activeTab === 'simulator' && <ViewmodelViewport />}
        {activeTab === 'code' && <CodeExplorer />}
        {activeTab === 'migration' && <MigrationView mode="migration" />}
        {activeTab === 'build' && <MigrationView mode="build" />}
      </main>

      {isDriveModalOpen && (
        <div
          className="fixed inset-0 z-40 bg-slate-950/75 backdrop-blur-sm flex items-center justify-center p-4"
          role="dialog"
          aria-modal="true"
          aria-label="Загрузка мода на Google Диск"
        >
          <div className="w-full max-w-2xl rounded-2xl border border-slate-800 bg-[#0B1120] p-5 shadow-2xl space-y-4">
            <div className="flex items-center justify-between">
              <span className="text-sm font-semibold text-white">
                Google Диск — Hold My Items 1.8.9
              </span>
              <button
                type="button"
                onClick={() => setIsDriveModalOpen(false)}
                className="p-1 rounded-lg text-slate-400 hover:text-white hover:bg-slate-800 transition-colors cursor-pointer"
                aria-label="Закрыть окно"
              >
                <X className="w-4 h-4" />
              </button>
            </div>
            <GoogleDriveUploader compact />
          </div>
        </div>
      )}
    </div>
  );
}
