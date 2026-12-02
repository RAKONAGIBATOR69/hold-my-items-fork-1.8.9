import http from 'node:http';
import fs from 'node:fs';
import path from 'node:path';
import { fileURLToPath } from 'node:url';

const __dirname = path.dirname(fileURLToPath(import.meta.url));
const releaseDir = path.join(__dirname, 'release');
const port = Number(process.env.PORT) || 3000;

function escapeHtml(str) {
  return String(str)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

function formatBytes(bytes) {
  if (bytes < 1024) return `${bytes} B`;
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`;
  return `${(bytes / (1024 * 1024)).toFixed(2)} MB`;
}

function getReleaseFiles() {
  if (!fs.existsSync(releaseDir)) return [];
  return fs
    .readdirSync(releaseDir, { withFileTypes: true })
    .filter((entry) => entry.isFile())
    .map((entry) => {
      const fullPath = path.join(releaseDir, entry.name);
      const stat = fs.statSync(fullPath);
      return {
        name: entry.name,
        size: stat.size,
      };
    })
    .sort((a, b) => a.name.localeCompare(b.name));
}

const server = http.createServer((req, res) => {
  const url = new URL(req.url || '/', `http://localhost:${port}`);

  if (url.pathname === '/health') {
    res.writeHead(200, { 'Content-Type': 'application/json; charset=utf-8' });
    res.end(JSON.stringify({ status: 'ok' }));
    return;
  }

  if (url.pathname.startsWith('/release/')) {
    const requestedName = decodeURIComponent(url.pathname.slice('/release/'.length));
    const files = getReleaseFiles();
    const matched = files.find((file) => file.name === requestedName);
    if (!matched) {
      res.writeHead(404, { 'Content-Type': 'text/plain; charset=utf-8' });
      res.end('File not found');
      return;
    }

    const filePath = path.join(releaseDir, matched.name);
    const contentType = matched.name.endsWith('.jar')
      ? 'application/java-archive'
      : matched.name.endsWith('.zip')
        ? 'application/zip'
        : 'application/octet-stream';

    res.writeHead(200, {
      'Content-Type': contentType,
      'Content-Length': String(matched.size),
      'Content-Disposition': `attachment; filename="${matched.name}"`,
    });
    fs.createReadStream(filePath).pipe(res);
    return;
  }

  const files = getReleaseFiles();
  const listHtml = files
    .map(
      (file) => `
        <a class="file-row" href="/release/${encodeURIComponent(file.name)}">
          <span class="file-name">${escapeHtml(file.name)}</span>
          <span class="file-size">${escapeHtml(formatBytes(file.size))}</span>
        </a>`
    )
    .join('');

  const html = `<!doctype html>
<html lang="ru">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>Hold My Items 1.8.9 Forge Port</title>
  <meta name="description" content="Minecraft 1.8.9 Forge port of Hold My Items - Reforged with Mixin hooks, 3D bucket models, and an interactive first-person animation simulator." />
  <style>
    :root { color-scheme: dark; }
    * { box-sizing: border-box; }
    body {
      margin: 0;
      min-height: 100vh;
      font-family: ui-sans-serif, system-ui, -apple-system, Segoe UI, Roboto, sans-serif;
      background: #111318;
      color: #edf0f7;
      display: grid;
      place-items: center;
      padding: 24px;
    }
    main {
      width: 100%;
      max-width: 680px;
      background: #191d26;
      border: 1px solid #2a3140;
      border-radius: 14px;
      padding: 28px;
    }
    h1 {
      margin: 0 0 8px;
      font-size: 1.4rem;
      font-weight: 700;
    }
    p {
      margin: 0 0 20px;
      color: #a6b0c3;
      line-height: 1.5;
      font-size: 0.95rem;
    }
    .files {
      display: flex;
      flex-direction: column;
      gap: 10px;
    }
    .file-row {
      display: flex;
      justify-content: space-between;
      align-items: center;
      gap: 16px;
      padding: 12px 14px;
      background: #12161e;
      border: 1px solid #272e3d;
      border-radius: 10px;
      color: #eef2fb;
      text-decoration: none;
    }
    .file-row:hover {
      border-color: #5b8cff;
      background: #161b26;
    }
    .file-name {
      font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
      font-size: 0.88rem;
      word-break: break-all;
    }
    .file-size {
      color: #8f9bb3;
      font-size: 0.82rem;
      white-space: nowrap;
    }
  </style>
</head>
<body>
  <main>
    <h1>Hold My Items — Minecraft 1.8.9 Forge</h1>
    <p>Репозиторий содержит исходный код мода в <code>forge-1.8.9-port/</code> и готовые сборки в <code>release/</code>.</p>
    <div class="files">${listHtml || '<p>Файлы релиза не найдены.</p>'}</div>
  </main>
</body>
</html>`;

  res.writeHead(200, { 'Content-Type': 'text/html; charset=utf-8' });
  res.end(html);
});

server.listen(port, '0.0.0.0', () => {
  console.log(`Server listening on http://0.0.0.0:${port}`);
});
