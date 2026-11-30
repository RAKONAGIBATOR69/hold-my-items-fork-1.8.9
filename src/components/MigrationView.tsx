import React, { useState } from 'react';
import { Check, Copy, Download, ExternalLink } from 'lucide-react';
import { GoogleDriveUploader } from './GoogleDriveUploader';

interface MigrationRow {
  area: string;
  modernApi: string;
  forge189Api: string;
  notes: string;
}

const MIGRATION_ROWS: MigrationRow[] = [
  {
    area: 'Рендер руки от первого лица',
    modernApi: 'ItemInHandRenderer.renderArmWithItem',
    forge189Api: 'ItemRenderer.renderItemInFirstPerson (func_78440_a)',
    notes: 'В 1.8.9 нет второй руки (offhand) и ItemDisplayContext — используется TransformType.FIRST_PERSON.',
  },
  {
    area: 'Матрицы и трансформации',
    modernApi: 'PoseStack + Axis.XP/YP/ZP',
    forge189Api: 'GlStateManager.pushMatrix / translate / rotate / scale',
    notes: 'Все 3D-сдвиги, повороты и скейлы переведены на стек OpenGL-матриц LWJGL 2.',
  },
  {
    area: 'Синхронизация DeltaTime',
    modernApi: 'GLFW.glfwGetTime() + RenderSystem.recordRenderCall',
    forge189Api: 'Sys.getTime() / Sys.getTimerResolution() + RenderTickEvent',
    notes: 'Пружинные маятники факела и сквиш слизи работают независимо от FPS.',
  },
  {
    area: 'Длительность взмаха руки',
    modernApi: 'LivingEntity.getCurrentSwingDuration()',
    forge189Api: 'EntityLivingBase.getArmSwingAnimationEnd() (func_82166_i)',
    notes: '@ModifyConstant(intValue = 6) в MixinEntityLivingBase подставляет swingSpeed (6–12 тиков).',
  },
  {
    area: 'Действия предметов и блок мечом',
    modernApi: 'UseAnim (EAT, DRINK, BLOCK, BOW, CROSSBOW)',
    forge189Api: 'EnumAction (EAT, DRINK, BLOCK, BOW)',
    notes: 'Добавлена полноценная 1.8.9-анимация блока мечом (EnumAction.BLOCK) с удержанием рукояти.',
  },
  {
    area: 'Классификация предметов и блоков',
    modernApi: 'ItemTags / BlockTags / DataComponents',
    forge189Api: 'RenderHelper189 (instanceof ItemSword, BlockTorch, BlockPane...)',
    notes: 'Заменяет дата-теги 1.20+ на прямые проверки классов и атрибутов SharedMonsterAttributes.',
  },
  {
    area: '3D-модели вёдер',
    modernApi: 'assets/minecraft/textures/item/ + firstperson_righthand',
    forge189Api: 'assets/minecraft/textures/items/ + firstperson / thirdperson',
    notes: 'Модели bucket, water_bucket, lava_bucket, milk_bucket и PNG-текстуры сконвертированы под формат 1.8.9.',
  },
  {
    area: 'Конфигурация и GUI',
    modernApi: 'ForgeConfigSpec + ConfigurationScreen',
    forge189Api: 'Configuration + IModGuiFactory (GuiConfig)',
    notes: 'Настройки доступны прямо в меню Mods -> Hold My Items -> Config.',
  },
];

interface MigrationViewProps {
  mode: 'migration' | 'build';
}

export const MigrationView: React.FC<MigrationViewProps> = ({ mode }) => {
  const [copiedUrl, setCopiedUrl] = useState(false);

  const copyDirectLink = async () => {
    const url = `${window.location.origin}/api/download/jar`;
    try {
      await navigator.clipboard.writeText(url);
      setCopiedUrl(true);
      window.setTimeout(() => setCopiedUrl(false), 1800);
    } catch {
      // Ignore clipboard restriction
    }
  };

  if (mode === 'build') {
    return (
      <div className="max-w-4xl mx-auto px-6 py-10 space-y-8">
        <div className="border-b border-slate-800 pb-6">
          <h1 className="text-2xl font-semibold tracking-tight text-white">
            Готовый JAR-файл и сборка для Minecraft 1.8.9 Forge
          </h1>
          <p className="mt-2 text-sm text-slate-400">
            Мод уже скомпилирован под Forge 1.8.9-11.15.1.2318 с помощью Eclipse Temurin JDK 8, Gradle 4.10.3 и Sponge Mixin 0.7.11 (refmap создан автоматически).
          </p>
        </div>

        <GoogleDriveUploader />

        <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
          <div className="rounded-xl bg-slate-900/70 border border-slate-800 p-5">
            <div className="text-xs font-mono text-emerald-400 mb-2">01. Прямая HTTP-загрузка</div>
            <p className="text-sm text-slate-300 leading-relaxed">
              Ссылки открывают прямой поток <span className="font-mono text-slate-100">Content-Disposition: attachment</span> вне iframe — файл сохраняется на диск целиком (~1 МБ).
            </p>
          </div>
          <div className="rounded-xl bg-slate-900/70 border border-slate-800 p-5">
            <div className="text-xs font-mono text-emerald-400 mb-2">02. Проверка размера</div>
            <p className="text-sm text-slate-300 leading-relaxed">
              Перед загрузкой на Диск убедитесь, что файл весит <span className="font-mono text-slate-100">~995 КБ</span> (.jar) или <span className="font-mono text-slate-100">~891 КБ</span> (.zip), а не 0 Б.
            </p>
          </div>
          <div className="rounded-xl bg-slate-900/70 border border-slate-800 p-5">
            <div className="text-xs font-mono text-emerald-400 mb-2">03. Запуск в игре</div>
            <p className="text-sm text-slate-300 leading-relaxed">
              Поместите файл в <span className="font-mono text-slate-100">.minecraft/mods</span> под <span className="font-mono text-slate-100">Forge 1.8.9-11.15.1.2318</span> на Java 8.
            </p>
          </div>
        </div>

        <div className="rounded-xl bg-[#070B14] border border-slate-800 p-5 space-y-3">
          <div className="flex items-center justify-between gap-4">
            <div className="text-xs font-medium text-slate-400">Команды пересборки (под JDK 8)</div>
            <button
              type="button"
              onClick={copyDirectLink}
              className="inline-flex items-center gap-1.5 text-xs text-emerald-400 hover:text-emerald-300 transition-colors cursor-pointer"
            >
              {copiedUrl ? <Check className="w-3.5 h-3.5" /> : <Copy className="w-3.5 h-3.5" />}
              <span>{copiedUrl ? 'Ссылка скопирована' : 'Копировать прямую ссылку на .jar'}</span>
            </button>
          </div>
          <pre className="text-xs font-mono text-emerald-300 overflow-x-auto leading-relaxed">{`gradle setupCiWorkspace build`}</pre>
          <p className="text-xs text-slate-400">
            Собранный файл: <span className="font-mono text-slate-300">build/libs/holdmyitems-reforged-1.8.9-2.0.0-1.8.9.jar</span> (1 018 667 байт).
          </p>
        </div>

        <div className="flex flex-wrap items-center justify-between gap-4 pt-2 border-t border-slate-800">
          <div className="text-sm text-slate-400">
            Лицензия оригинала и порта: MIT License
          </div>
          <div className="flex flex-wrap items-center gap-3">
            <a
              href="/api/download/src-zip"
              target="_blank"
              rel="noopener noreferrer"
              download="holdmyitems-1.8.9-forge-src.zip"
              className="inline-flex items-center gap-2 px-4 py-2 rounded-lg border border-slate-700 hover:border-slate-500 text-slate-200 text-sm font-medium transition-colors whitespace-nowrap shrink-0"
            >
              <Download className="w-4 h-4" />
              <span>Исходники (.zip)</span>
            </a>
            <a
              href="/api/download/jar-zip"
              target="_blank"
              rel="noopener noreferrer"
              download="holdmyitems-1.8.9-mod-jar.zip"
              className="inline-flex items-center gap-2 px-4 py-2 rounded-lg border border-emerald-500/60 hover:border-emerald-400 text-emerald-300 text-sm font-medium transition-colors whitespace-nowrap shrink-0"
            >
              <Download className="w-4 h-4" />
              <span>Мод .jar в .zip</span>
            </a>
            <a
              href="/api/download/jar"
              target="_blank"
              rel="noopener noreferrer"
              download="holdmyitems-reforged-1.8.9-2.0.0-1.8.9.jar"
              className="inline-flex items-center gap-2 px-4 py-2 rounded-lg bg-emerald-500 hover:bg-emerald-400 text-slate-950 text-sm font-semibold transition-colors whitespace-nowrap shrink-0"
            >
              <Download className="w-4 h-4" />
              <span>Скачать готовый .jar</span>
            </a>
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="max-w-6xl mx-auto px-6 py-10 space-y-8">
      <div className="border-b border-slate-800 pb-6 flex flex-col md:flex-row md:items-end justify-between gap-4">
        <div>
          <h1 className="text-2xl font-semibold tracking-tight text-white">
            Найденные исходники и карта портирования API
          </h1>
          <p className="mt-2 text-sm text-slate-400 max-w-3xl">
            Ссылка ведёт на мод <span className="text-slate-200 font-medium">Hold My Items - Reforged</span> (порт оригинального Fabric-мода от <span className="text-slate-200">thesapling</span> на Forge/NeoForge от <span className="text-slate-200">bene2212</span> под лицензией MIT).
          </p>
        </div>
        <div className="flex items-center gap-4 text-xs text-slate-300 shrink-0">
          <a
            href="https://modrinth.com/mod/hold-my-items-reforged"
            target="_blank"
            rel="noreferrer"
            className="inline-flex items-center gap-1 hover:text-emerald-400 transition-colors"
          >
            <span>Modrinth (MIT)</span>
            <ExternalLink className="w-3.5 h-3.5" />
          </a>
          <span aria-hidden="true" className="text-slate-600">·</span>
          <a
            href="https://github.com/Leclowndu93150/Hold-My-Items-Neo"
            target="_blank"
            rel="noreferrer"
            className="inline-flex items-center gap-1 hover:text-emerald-400 transition-colors"
          >
            <span>Hold-My-Items-Neo (GitHub)</span>
            <ExternalLink className="w-3.5 h-3.5" />
          </a>
        </div>
      </div>

      <div className="rounded-xl border border-slate-800 overflow-hidden bg-slate-900/50">
        <div className="overflow-x-auto">
          <table className="w-full text-left border-collapse">
            <thead>
              <tr className="border-b border-slate-800 bg-slate-900/90 text-xs font-medium text-slate-400">
                <th className="py-3 px-4">Подсистема</th>
                <th className="py-3 px-4">1.20.1 / 1.21 API</th>
                <th className="py-3 px-4">Forge 1.8.9 (MCP stable_22)</th>
                <th className="py-3 px-4">Детали адаптации</th>
              </tr>
            </thead>
            <tbody className="divide-y divide-slate-800/70 text-sm">
              {MIGRATION_ROWS.map((row) => (
                <tr key={row.area} className="hover:bg-slate-800/30">
                  <td className="py-3.5 px-4 font-medium text-slate-100 whitespace-nowrap">
                    {row.area}
                  </td>
                  <td className="py-3.5 px-4 font-mono text-xs text-slate-400">
                    {row.modernApi}
                  </td>
                  <td className="py-3.5 px-4 font-mono text-xs text-emerald-300">
                    {row.forge189Api}
                  </td>
                  <td className="py-3.5 px-4 text-xs text-slate-300 leading-relaxed">
                    {row.notes}
                  </td>
                </tr>
              ))}
            </tbody>
          </table>
        </div>
      </div>
    </div>
  );
};
