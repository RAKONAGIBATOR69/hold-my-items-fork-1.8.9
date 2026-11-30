import { getApp, getApps, initializeApp } from 'firebase/app';
import {
  getAuth,
  GoogleAuthProvider,
  onAuthStateChanged,
  signInWithPopup,
  User,
} from 'firebase/auth';
import firebaseConfig from '../../firebase-applet-config.json';

export const SCOPES = ['https://www.googleapis.com/auth/drive.file'] as const;

export type ModArchiveKind = 'jar' | 'jar-zip' | 'src-zip';

export interface ModArchiveOption {
  kind: ModArchiveKind;
  endpoint: string;
  fileName: string;
  mimeType: string;
  title: string;
  subtitle: string;
  sizeLabel: string;
}

export const MOD_ARCHIVES: ModArchiveOption[] = [
  {
    kind: 'jar',
    endpoint: '/api/download/jar',
    fileName: 'holdmyitems-reforged-1.8.9-2.0.0-1.8.9.jar',
    mimeType: 'application/java-archive',
    title: 'Готовый мод (.jar)',
    subtitle: 'Для папки .minecraft/mods под Forge 1.8.9',
    sizeLabel: '~995 КБ',
  },
  {
    kind: 'jar-zip',
    endpoint: '/api/download/jar-zip',
    fileName: 'holdmyitems-1.8.9-mod-jar.zip',
    mimeType: 'application/zip',
    title: 'Мод .jar внутри .zip',
    subtitle: 'Архив для удобного хранения и пересылки',
    sizeLabel: '~891 КБ',
  },
  {
    kind: 'src-zip',
    endpoint: '/api/download/src-zip',
    fileName: 'holdmyitems-1.8.9-forge-src.zip',
    mimeType: 'application/zip',
    title: 'Исходный код Gradle (.zip)',
    subtitle: 'Полный проект порта под ForgeGradle 2.1',
    sizeLabel: '~35 КБ',
  },
];

export interface DriveUploadResult {
  id: string;
  name: string;
  size?: string;
  webViewLink: string;
}

export class DriveUploadError extends Error {
  code: 'AUTH_REQUIRED' | 'AUTH_EXPIRED' | 'PERMISSION_DENIED' | 'API_DISABLED' | 'UPLOAD_FAILED';
  actionUrl?: string;

  constructor(
    code: DriveUploadError['code'],
    message: string,
    actionUrl?: string
  ) {
    super(message);
    this.name = 'DriveUploadError';
    this.code = code;
    this.actionUrl = actionUrl;
  }
}

const app = getApps().length > 0 ? getApp() : initializeApp(firebaseConfig);
const auth = getAuth(app);

const provider = new GoogleAuthProvider();
for (const scope of SCOPES) {
  provider.addScope(scope);
}
provider.setCustomParameters({
  prompt: 'consent select_account',
  include_granted_scopes: 'true',
});

let isSigningIn = false;
let cachedAccessToken: string | null = null;

export const initAuth = (
  onAuthSuccess?: (user: User, token: string) => void,
  onAuthFailure?: (user: User | null) => void
) => {
  return onAuthStateChanged(auth, (user: User | null) => {
    if (user) {
      if (cachedAccessToken) {
        onAuthSuccess?.(user, cachedAccessToken);
      } else if (!isSigningIn) {
        cachedAccessToken = null;
        onAuthFailure?.(user);
      }
    } else {
      cachedAccessToken = null;
      onAuthFailure?.(null);
    }
  });
};

async function verifyTokenHasDriveScope(token: string): Promise<boolean> {
  try {
    const res = await fetch(
      `https://www.googleapis.com/oauth2/v3/tokeninfo?access_token=${encodeURIComponent(token)}`
    );
    if (!res.ok) return true;
    const info = (await res.json()) as { scope?: string };
    if (!info.scope) return true;
    const scopes = info.scope.split(/\s+/);
    return (
      scopes.includes('https://www.googleapis.com/auth/drive.file') ||
      scopes.includes('https://www.googleapis.com/auth/drive')
    );
  } catch {
    return true;
  }
}

export const googleSignIn = async (): Promise<{
  user: User;
  accessToken: string;
}> => {
  try {
    isSigningIn = true;
    const result = await signInWithPopup(auth, provider);
    const credential = GoogleAuthProvider.credentialFromResult(result);
    if (!credential?.accessToken) {
      throw new Error('Не удалось получить токен доступа Google Drive.');
    }

    const hasDriveScope = await verifyTokenHasDriveScope(credential.accessToken);
    if (!hasDriveScope) {
      cachedAccessToken = null;
      throw new DriveUploadError(
        'PERMISSION_DENIED',
        'В окне входа Google не была отмечена галочка доступа к Google Диску. Нажмите Sign in with Google ещё раз и разрешите доступ к файлам Google Диска.'
      );
    }

    cachedAccessToken = credential.accessToken;
    return { user: result.user, accessToken: cachedAccessToken };
  } finally {
    isSigningIn = false;
  }
};

export const getAccessToken = (): string | null => cachedAccessToken;

export const logout = async (): Promise<void> => {
  cachedAccessToken = null;
  await auth.signOut();
};

function sanitizeDriveWebUrl(rawUrl: unknown, fileId: string): string {
  if (typeof rawUrl === 'string') {
    try {
      const parsed = new URL(rawUrl);
      if (parsed.protocol === 'https:' && parsed.hostname.endsWith('google.com')) {
        return parsed.toString();
      }
    } catch {
      // Fallback below
    }
  }
  return `https://drive.google.com/file/d/${encodeURIComponent(fileId)}/view`;
}

function sanitizeGoogleConsoleUrl(rawUrl: unknown): string | undefined {
  if (typeof rawUrl !== 'string') return undefined;
  try {
    const parsed = new URL(rawUrl);
    if (
      parsed.protocol === 'https:' &&
      (parsed.hostname === 'console.cloud.google.com' ||
        parsed.hostname === 'console.developers.google.com')
    ) {
      return parsed.toString();
    }
  } catch {
    // Ignore invalid URL
  }
  return undefined;
}

export async function uploadModToDrive(
  kind: ModArchiveKind
): Promise<DriveUploadResult> {
  const token = cachedAccessToken;
  if (!token) {
    throw new DriveUploadError(
      'AUTH_REQUIRED',
      'Войдите в аккаунт Google, чтобы загрузить файл.'
    );
  }

  const target = MOD_ARCHIVES.find((item) => item.kind === kind);
  if (!target) {
    throw new DriveUploadError(
      'UPLOAD_FAILED',
      'Неизвестный тип файла для загрузки.'
    );
  }

  const fileRes = await fetch(target.endpoint, { cache: 'no-store' });
  if (!fileRes.ok) {
    throw new DriveUploadError(
      'UPLOAD_FAILED',
      `Не удалось получить файл с сервера (${fileRes.status}).`
    );
  }

  const fileBlob = await fileRes.blob();
  if (fileBlob.size === 0) {
    throw new DriveUploadError('UPLOAD_FAILED', 'Сервер вернул пустой файл.');
  }

  const boundary = `hmi_drive_${crypto.randomUUID()}`;
  const metadata = JSON.stringify({
    name: target.fileName,
    description: 'Hold My Items - Reforged (Minecraft 1.8.9 Forge)',
  });

  const headerPart =
    `--${boundary}\r\n` +
    `Content-Type: application/json; charset=UTF-8\r\n\r\n` +
    `${metadata}\r\n` +
    `--${boundary}\r\n` +
    `Content-Type: ${target.mimeType}\r\n\r\n`;
  const footerPart = `\r\n--${boundary}--`;

  const multipartBody = new Blob([headerPart, fileBlob, footerPart], {
    type: `multipart/related; boundary=${boundary}`,
  });

  const uploadRes = await fetch(
    'https://www.googleapis.com/upload/drive/v3/files?uploadType=multipart&fields=id,name,size,webViewLink',
    {
      method: 'POST',
      headers: {
        Authorization: `Bearer ${token}`,
        'Content-Type': `multipart/related; boundary=${boundary}`,
      },
      body: multipartBody,
    }
  );

  if (uploadRes.status === 401) {
    cachedAccessToken = null;
    throw new DriveUploadError(
      'AUTH_EXPIRED',
      'Сессия Google Drive истекла. Нажмите Sign in with Google, чтобы повторить отправку.'
    );
  }

  if (!uploadRes.ok) {
    const errJson = await uploadRes.json().catch(() => null);
    const googleErr = errJson?.error;
    const reason: string =
      googleErr?.errors?.[0]?.reason || googleErr?.status || '';
    const message: string = googleErr?.message || '';
    const activationUrl = sanitizeGoogleConsoleUrl(
      googleErr?.details?.find?.((d: any) => d?.metadata?.activationUrl)
        ?.metadata?.activationUrl ||
        message.match(/https:\/\/console\.(?:developers|cloud)\.google\.com[^\s"']+/)?.[0]
    );

    if (
      uploadRes.status === 403 &&
      (reason === 'insufficientPermissions' ||
        message.toLowerCase().includes('insufficient'))
    ) {
      cachedAccessToken = null;
      throw new DriveUploadError(
        'PERMISSION_DENIED',
        'Не выдано разрешение на сохранение файлов на Google Диск. Нажмите Sign in with Google и обязательно отметьте галочку доступа к Google Диску.'
      );
    }

    if (
      uploadRes.status === 403 &&
      (reason === 'accessNotConfigured' ||
        reason === 'PERMISSION_DENIED' ||
        message.toLowerCase().includes('has not been used in project') ||
        message.toLowerCase().includes('disabled'))
    ) {
      const isManagedProject =
        firebaseConfig.projectId.startsWith('gen-lang-client-');
      if (isManagedProject) {
        throw new DriveUploadError(
          'API_DISABLED',
          'В автоматически созданном проекте среды запуска не включён Google Drive API, и у вашего аккаунта нет прав администратора для его включения. Чтобы загружать файлы напрямую на Google Диск, создайте свой проект в Google Cloud Console, включите в нём Google Drive API и отправьте его Project ID в чат.'
        );
      }

      throw new DriveUploadError(
        'API_DISABLED',
        `В проекте Google Cloud (${firebaseConfig.projectId}) не включён Google Drive API. Включите его по ссылке ниже и повторите отправку.`,
        activationUrl ||
          `https://console.cloud.google.com/apis/library/drive.googleapis.com?project=${encodeURIComponent(firebaseConfig.projectId)}`
      );
    }

    throw new DriveUploadError(
      'UPLOAD_FAILED',
      `Ошибка Google Drive (${uploadRes.status}${reason ? ` / ${reason}` : ''}): ${message || 'не удалось загрузить файл'}`
    );
  }

  const data = (await uploadRes.json()) as {
    id?: string;
    name?: string;
    size?: string;
    webViewLink?: string;
  };

  if (!data.id) {
    throw new DriveUploadError(
      'UPLOAD_FAILED',
      'Google Drive не вернул идентификатор файла.'
    );
  }

  return {
    id: data.id,
    name: data.name || target.fileName,
    size: data.size,
    webViewLink: sanitizeDriveWebUrl(data.webViewLink, data.id),
  };
}
