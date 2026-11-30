import React, { useMemo, useState } from 'react';
import { Check, Copy, FileCode2, Search } from 'lucide-react';
import { PORT_FILES, PortFileEntry } from '../data/portFiles';

export const CodeExplorer: React.FC = () => {
  const [selectedPath, setSelectedPath] = useState<string>(
    PORT_FILES.find((f) => f.name === 'MixinItemRenderer.java')?.path ?? PORT_FILES[0]?.path ?? ''
  );
  const [query, setQuery] = useState('');
  const [copied, setCopied] = useState(false);

  const filteredFiles = useMemo(() => {
    const q = query.trim().toLowerCase();
    if (!q) return PORT_FILES;
    return PORT_FILES.filter(
      (f) => f.path.toLowerCase().includes(q) || f.content.toLowerCase().includes(q)
    );
  }, [query]);

  const activeFile: PortFileEntry | undefined =
    PORT_FILES.find((f) => f.path === selectedPath) ?? filteredFiles[0];

  const handleCopy = async () => {
    if (!activeFile) return;
    try {
      await navigator.clipboard.writeText(activeFile.content);
      setCopied(true);
      window.setTimeout(() => setCopied(false), 1800);
    } catch {
      // Fallback ignored
    }
  };

  return (
    <div className="max-w-[1400px] mx-auto px-6 py-8">
      <div className="mb-6 flex flex-col sm:flex-row sm:items-end justify-between gap-4 border-b border-slate-800 pb-5">
        <div>
          <h1 className="text-2xl font-semibold tracking-tight text-white">
            Исходный код порта Forge 1.8.9
          </h1>
          <p className="mt-1.5 text-sm text-slate-400">
            Полный проект на ForgeGradle 2.1, Sponge Mixin 0.7.11 и маппингах MCP stable_22 · {PORT_FILES.length} текстовых файлов и 5 PNG-текстур
          </p>
        </div>
        <div className="relative w-full sm:w-72">
          <Search className="w-4 h-4 text-slate-400 absolute left-3 top-1/2 -translate-y-1/2 pointer-events-none" />
          <input
            type="text"
            value={query}
            onChange={(e) => setQuery(e.target.value)}
            placeholder="Поиск по файлам или коду..."
            className="w-full pl-9 pr-3 py-2 rounded-lg bg-slate-900 border border-slate-800 text-sm text-slate-100 placeholder:text-slate-500 focus:outline-none focus:border-emerald-500"
          />
        </div>
      </div>

      <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
        {/* Sidebar File Tree */}
        <aside className="lg:col-span-4 rounded-xl bg-slate-900/70 border border-slate-800 overflow-hidden">
          <div className="px-4 py-3 border-b border-slate-800 text-xs font-medium text-slate-400">
            Файлы проекта ({filteredFiles.length})
          </div>
          <div className="divide-y divide-slate-800/60 max-h-[640px] overflow-y-auto">
            {filteredFiles.length === 0 ? (
              <div className="px-4 py-8 text-center text-sm text-slate-500">
                Ничего не найдено по запросу «{query}»
              </div>
            ) : (
              filteredFiles.map((file) => {
                const isActive = activeFile?.path === file.path;
                return (
                  <button
                    key={file.path}
                    type="button"
                    onClick={() => setSelectedPath(file.path)}
                    className={`w-full text-left px-4 py-2.5 flex items-center justify-between gap-3 transition-colors cursor-pointer ${
                      isActive
                        ? 'bg-emerald-500/15 text-emerald-300'
                        : 'text-slate-300 hover:bg-slate-800/60 hover:text-white'
                    }`}
                  >
                    <div className="flex items-center gap-2.5 min-w-0">
                      <FileCode2 className="w-4 h-4 shrink-0 text-slate-400" />
                      <div className="min-w-0">
                        <div className="text-sm font-medium truncate">{file.name}</div>
                        <div className="text-xs text-slate-500 truncate">{file.path}</div>
                      </div>
                    </div>
                    <span className="text-xs font-mono tabular-nums text-slate-500 shrink-0">
                      {file.lines}
                    </span>
                  </button>
                );
              })
            )}
          </div>
        </aside>

        {/* Code Viewer */}
        <section className="lg:col-span-8 rounded-xl bg-[#070B14] border border-slate-800 overflow-hidden">
          {activeFile ? (
            <>
              <div className="px-4 py-3 border-b border-slate-800 flex items-center justify-between gap-4 bg-slate-900/60">
                <div className="min-w-0">
                  <div className="text-sm font-mono text-slate-200 truncate">
                    {activeFile.path}
                  </div>
                </div>
                <button
                  type="button"
                  onClick={handleCopy}
                  className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-slate-800 hover:bg-slate-700 text-xs font-medium text-slate-200 transition-colors whitespace-nowrap shrink-0 cursor-pointer"
                >
                  {copied ? (
                    <>
                      <Check className="w-3.5 h-3.5 text-emerald-400" />
                      <span>Скопировано</span>
                    </>
                  ) : (
                    <>
                      <Copy className="w-3.5 h-3.5" />
                      <span>Копировать</span>
                    </>
                  )}
                </button>
              </div>
              <div className="overflow-x-auto max-h-[640px] overflow-y-auto p-4">
                <table className="w-full border-collapse text-xs font-mono leading-relaxed">
                  <tbody>
                    {activeFile.content.split('\n').map((line, idx) => (
                      <tr key={idx} className="hover:bg-slate-900/60">
                        <td className="select-none pr-4 text-right text-slate-600 tabular-nums align-top w-10">
                          {idx + 1}
                        </td>
                        <td className="text-slate-200 whitespace-pre">{line || ' '}</td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              </div>
            </>
          ) : (
            <div className="p-8 text-center text-sm text-slate-500">
              Выберите файл слева для просмотра.
            </div>
          )}
        </section>
      </div>
    </div>
  );
};
