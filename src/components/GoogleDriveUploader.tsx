import React, { useEffect, useState } from 'react';
import type { User } from 'firebase/auth';
import {
  AlertCircle,
  CheckCircle2,
  CloudUpload,
  ExternalLink,
  FileArchive,
  Loader2,
  LogOut,
  X,
} from 'lucide-react';
import {
  DriveUploadError,
  DriveUploadResult,
  getAccessToken,
  googleSignIn,
  initAuth,
  logout,
  MOD_ARCHIVES,
  ModArchiveKind,
  ModArchiveOption,
  uploadModToDrive,
} from '../services/googleDrive';
import { GoogleSignInButton } from './GoogleSignInButton';

interface GoogleDriveUploaderProps {
  compact?: boolean;
}

export const GoogleDriveUploader: React.FC<GoogleDriveUploaderProps> = ({
  compact = false,
}) => {
  const [user, setUser] = useState<User | null>(null);
  const [needsAuth, setNeedsAuth] = useState<boolean>(() => !getAccessToken());
  const [isLoggingIn, setIsLoggingIn] = useState(false);
  const [selectedKind, setSelectedKind] = useState<ModArchiveKind>('jar');
  const [confirmTarget, setConfirmTarget] = useState<ModArchiveOption | null>(
    null
  );
  const [isUploading, setIsUploading] = useState(false);
  const [uploadResult, setUploadResult] = useState<DriveUploadResult | null>(
    null
  );
  const [errorMessage, setErrorMessage] = useState<string | null>(null);
  const [errorActionUrl, setErrorActionUrl] = useState<string | null>(null);
  const [preloadedFile, setPreloadedFile] = useState<File | null>(null);
  const [shareStatus, setShareStatus] = useState<string | null>(null);

  useEffect(() => {
    const unsubscribe = initAuth(
      (signedInUser) => {
        setUser(signedInUser);
        setNeedsAuth(false);
      },
      (signedInUser) => {
        setUser(signedInUser);
        setNeedsAuth(true);
      }
    );
    return () => unsubscribe();
  }, []);

  const selectedOption =
    MOD_ARCHIVES.find((item) => item.kind === selectedKind) || MOD_ARCHIVES[0];

  useEffect(() => {
    let cancelled = false;
    setPreloadedFile(null);
    fetch(selectedOption.endpoint, { cache: 'no-store' })
      .then((res) => (res.ok ? res.blob() : null))
      .then((blob) => {
        if (cancelled || !blob || blob.size === 0) return;
        setPreloadedFile(
          new File([blob], selectedOption.fileName, {
            type: selectedOption.mimeType,
          })
        );
      })
      .catch(() => {
        // Ignore preload error
      });
    return () => {
      cancelled = true;
    };
  }, [selectedOption.endpoint, selectedOption.fileName, selectedOption.mimeType]);

  const handleNativeShare = async () => {
    setShareStatus(null);
    if (!preloadedFile) {
      setShareStatus('Файл ещё загружается в память, попробуйте через секунду.');
      return;
    }
    if (typeof navigator.share !== 'function') {
      setShareStatus('Этот браузер не поддерживает системное меню отправки файлов.');
      return;
    }
    try {
      const shareData: ShareData = {
        title: selectedOption.fileName,
        files: [preloadedFile],
      };
      if (typeof navigator.canShare === 'function' && !navigator.canShare(shareData)) {
        setShareStatus('Встроенный предпросмотр ограничивает системную отправку файлов.');
        return;
      }
      await navigator.share(shareData);
    } catch (err: any) {
      if (err?.name !== 'AbortError') {
        setShareStatus(
          'Системное меню отправки заблокировано окном предпросмотра. Откройте приложение в отдельной вкладке браузера.'
        );
      }
    }
  };

  const handleLogin = async () => {
    setIsLoggingIn(true);
    setErrorMessage(null);
    setErrorActionUrl(null);
    try {
      const result = await googleSignIn();
      setUser(result.user);
      setNeedsAuth(false);
    } catch (err: any) {
      const code = err?.code as string | undefined;
      if (code === 'auth/popup-closed-by-user') {
        setErrorMessage('Окно входа было закрыто до завершения авторизации.');
      } else if (code === 'auth/popup-blocked') {
        setErrorMessage(
          'Браузер заблокировал всплывающее окно входа. Разрешите pop-up для этого сайта.'
        );
      } else {
        setErrorMessage(
          err?.message || 'Не удалось войти через Google. Попробуйте ещё раз.'
        );
      }
    } finally {
      setIsLoggingIn(false);
    }
  };

  const handleLogout = async () => {
    await logout();
    setUser(null);
    setNeedsAuth(true);
    setUploadResult(null);
    setErrorMessage(null);
    setErrorActionUrl(null);
  };

  const handleRequestUpload = (option: ModArchiveOption) => {
    setErrorMessage(null);
    setErrorActionUrl(null);
    if (needsAuth || !getAccessToken()) {
      setNeedsAuth(true);
      setErrorMessage('Сначала войдите в Google, чтобы сохранить файл на Диск.');
      return;
    }
    setConfirmTarget(option);
  };

  const handleConfirmUpload = async () => {
    if (!confirmTarget) return;
    const target = confirmTarget;
    setConfirmTarget(null);
    setIsUploading(true);
    setErrorMessage(null);
    setErrorActionUrl(null);
    setUploadResult(null);

    try {
      const result = await uploadModToDrive(target.kind);
      setUploadResult(result);
    } catch (err: any) {
      if (err instanceof DriveUploadError) {
        if (
          err.code === 'AUTH_REQUIRED' ||
          err.code === 'AUTH_EXPIRED' ||
          err.code === 'PERMISSION_DENIED'
        ) {
          setNeedsAuth(true);
        }
        setErrorMessage(err.message);
        if (err.actionUrl) {
          setErrorActionUrl(err.actionUrl);
        }
      } else {
        setErrorMessage(
          err?.message || 'Не удалось загрузить файл на Google Диск.'
        );
      }
    } finally {
      setIsUploading(false);
    }
  };

  return (
    <div
      className={`rounded-xl border border-emerald-500/30 bg-slate-900/80 ${
        compact ? 'p-4 space-y-4' : 'p-6 space-y-5'
      }`}
    >
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div className="space-y-1">
          <div className="flex items-center gap-2 text-base font-semibold text-white">
            <CloudUpload className="w-5 h-5 text-emerald-400 shrink-0" />
            <span>Отправить мод напрямую на Google Диск</span>
          </div>
          <p className="text-xs text-slate-400 leading-relaxed">
            Файл передаётся напрямую с сервера в ваш Google Диск без сохранения на телефон или ПК — решает ошибку «Подготовка файлов».
          </p>
        </div>

        {!needsAuth && user && (
          <div className="flex items-center gap-3 shrink-0">
            <span className="text-xs text-slate-300 font-mono truncate max-w-[200px]">
              {user.email || user.displayName || 'Google подключён'}
            </span>
            <button
              type="button"
              onClick={handleLogout}
              className="inline-flex items-center gap-1.5 px-2.5 py-1.5 rounded-lg border border-slate-700 hover:border-slate-500 text-xs text-slate-300 hover:text-white transition-colors cursor-pointer"
            >
              <LogOut className="w-3.5 h-3.5" />
              <span>Выйти</span>
            </button>
          </div>
        )}
      </div>

      {needsAuth ? (
        <div className="rounded-lg bg-[#070B14] border border-slate-800 p-4 space-y-3">
          <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
            <p className="text-xs text-slate-300 leading-relaxed">
              Войдите в свой аккаунт Google и отметьте галочку доступа к Google Диску в окне входа, чтобы создать файл мода прямо в корне вашего Диска.
            </p>
            <div className="shrink-0 flex flex-wrap items-center gap-2">
              <GoogleSignInButton
                onClick={handleLogin}
                disabled={isLoggingIn}
                label={isLoggingIn ? 'Вход...' : 'Sign in with Google'}
              />
            </div>
          </div>
          <div className="pt-2 border-t border-slate-800/80 flex flex-wrap items-center justify-between gap-3">
            <span className="text-xs text-slate-400">
              Или передайте готовый <span className="font-mono text-slate-300">.jar</span> через системное меню устройства (если открыто в отдельной вкладке):
            </span>
            <button
              type="button"
              onClick={handleNativeShare}
              disabled={!preloadedFile}
              className="inline-flex items-center gap-2 px-3 py-1.5 rounded-lg border border-slate-700 hover:border-slate-500 disabled:opacity-50 text-slate-200 text-xs font-medium transition-colors cursor-pointer"
            >
              <span>Поделиться .jar</span>
            </button>
          </div>
          {shareStatus && (
            <p className="text-xs text-amber-300">{shareStatus}</p>
          )}
        </div>
      ) : (
        <div className="space-y-4">
          <div className="grid grid-cols-1 md:grid-cols-3 gap-3">
            {MOD_ARCHIVES.map((option) => {
              const active = option.kind === selectedKind;
              return (
                <button
                  key={option.kind}
                  type="button"
                  onClick={() => setSelectedKind(option.kind)}
                  className={`text-left rounded-lg border p-3.5 transition-colors cursor-pointer ${
                    active
                      ? 'border-emerald-500 bg-emerald-500/10'
                      : 'border-slate-800 bg-[#070B14] hover:border-slate-700'
                  }`}
                >
                  <div className="flex items-center justify-between gap-2">
                    <span className="text-sm font-medium text-white">
                      {option.title}
                    </span>
                    <span className="text-xs font-mono text-emerald-400">
                      {option.sizeLabel}
                    </span>
                  </div>
                  <p className="mt-1 text-xs text-slate-400">{option.subtitle}</p>
                  <p className="mt-2 text-[11px] font-mono text-slate-500 truncate">
                    {option.fileName}
                  </p>
                </button>
              );
            })}
          </div>

          <div className="flex flex-wrap items-center justify-between gap-3 pt-1">
            <div className="flex items-center gap-2 text-xs text-slate-400">
              <FileArchive className="w-4 h-4 text-slate-500 shrink-0" />
              <span className="font-mono text-slate-300">
                {selectedOption.fileName}
              </span>
            </div>

            <div className="flex flex-wrap items-center gap-2">
              <button
                type="button"
                onClick={handleNativeShare}
                disabled={!preloadedFile}
                className="inline-flex items-center gap-2 px-3.5 py-2 rounded-lg border border-slate-700 hover:border-slate-500 disabled:opacity-50 text-slate-200 text-xs font-medium transition-colors cursor-pointer"
              >
                <span>Поделиться файлом</span>
              </button>
              <button
                type="button"
                disabled={isUploading}
                onClick={() => handleRequestUpload(selectedOption)}
                className="inline-flex items-center gap-2 px-4 py-2 rounded-lg bg-emerald-500 hover:bg-emerald-400 disabled:opacity-60 text-slate-950 text-sm font-semibold transition-colors cursor-pointer"
              >
                {isUploading ? (
                  <>
                    <Loader2 className="w-4 h-4 animate-spin" />
                    <span>Загрузка на Google Диск...</span>
                  </>
                ) : (
                  <>
                    <CloudUpload className="w-4 h-4" />
                    <span>Загрузить на Google Диск</span>
                  </>
                )}
              </button>
            </div>
          </div>
          {shareStatus && (
            <p className="text-xs text-amber-300">{shareStatus}</p>
          )}
        </div>
      )}

      {errorMessage && (
        <div className="rounded-lg border border-rose-500/40 bg-rose-500/10 px-4 py-3 space-y-2 text-xs text-rose-200">
          <div className="flex items-start gap-2.5">
            <AlertCircle className="w-4 h-4 text-rose-400 shrink-0 mt-0.5" />
            <span>{errorMessage}</span>
          </div>
          {errorActionUrl && (
            <div className="pl-6">
              <a
                href={errorActionUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-rose-500/20 hover:bg-rose-500/30 border border-rose-400/40 text-rose-100 font-medium transition-colors"
              >
                <span>Включить Google Drive API</span>
                <ExternalLink className="w-3.5 h-3.5" />
              </a>
            </div>
          )}
        </div>
      )}

      {uploadResult && (
        <div className="rounded-lg border border-emerald-500/40 bg-emerald-500/10 px-4 py-3 flex flex-col sm:flex-row sm:items-center justify-between gap-3">
          <div className="flex items-start gap-2.5">
            <CheckCircle2 className="w-4 h-4 text-emerald-400 shrink-0 mt-0.5" />
            <div className="text-xs space-y-0.5">
              <div className="font-medium text-emerald-200">
                Файл успешно загружен на Google Диск
              </div>
              <div className="font-mono text-slate-300">{uploadResult.name}</div>
            </div>
          </div>
          <a
            href={uploadResult.webViewLink}
            target="_blank"
            rel="noopener noreferrer"
            className="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-lg bg-emerald-500 hover:bg-emerald-400 text-slate-950 text-xs font-semibold transition-colors whitespace-nowrap shrink-0"
          >
            <span>Открыть на Диске</span>
            <ExternalLink className="w-3.5 h-3.5" />
          </a>
        </div>
      )}

      {confirmTarget && (
        <div
          className="fixed inset-0 z-50 bg-slate-950/75 backdrop-blur-sm flex items-center justify-center p-4"
          role="dialog"
          aria-modal="true"
          aria-labelledby="drive-confirm-title"
        >
          <div className="w-full max-w-md rounded-xl border border-slate-700 bg-[#0F172A] p-6 space-y-4 shadow-2xl">
            <div className="flex items-start justify-between gap-4">
              <h2
                id="drive-confirm-title"
                className="text-base font-semibold text-white"
              >
                Подтвердить загрузку на Google Диск?
              </h2>
              <button
                type="button"
                onClick={() => setConfirmTarget(null)}
                className="text-slate-400 hover:text-white cursor-pointer"
                aria-label="Закрыть"
              >
                <X className="w-4 h-4" />
              </button>
            </div>

            <p className="text-sm text-slate-300 leading-relaxed">
              Будет создан новый файл в вашем аккаунте Google Диск
              {user?.email ? (
                <>
                  {' '}
                  (<span className="font-mono text-slate-100">{user.email}</span>)
                </>
              ) : null}
              :
            </p>

            <div className="rounded-lg bg-[#070B14] border border-slate-800 p-3 space-y-1 text-xs">
              <div className="font-mono text-emerald-300 break-all">
                {confirmTarget.fileName}
              </div>
              <div className="text-slate-400">
                Тип: {confirmTarget.title} · Размер: {confirmTarget.sizeLabel}
              </div>
            </div>

            <div className="flex items-center justify-end gap-3 pt-2">
              <button
                type="button"
                onClick={() => setConfirmTarget(null)}
                className="px-4 py-2 rounded-lg border border-slate-700 hover:border-slate-500 text-xs font-medium text-slate-300 hover:text-white transition-colors cursor-pointer"
              >
                Отмена
              </button>
              <button
                type="button"
                onClick={handleConfirmUpload}
                className="px-4 py-2 rounded-lg bg-emerald-500 hover:bg-emerald-400 text-xs font-semibold text-slate-950 transition-colors cursor-pointer"
              >
                Подтвердить и загрузить
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
