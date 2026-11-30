import express from 'express';
import fs from 'fs';
import path from 'path';
import { fileURLToPath } from 'url';
import { createServer as createViteServer } from 'vite';

const __filename = fileURLToPath(import.meta.url);
const __dirname = path.dirname(__filename);

const PORT = 3000;

interface DownloadTarget {
  filePath: string;
  downloadName: string;
}

const DOWNLOADS: Record<string, DownloadTarget> = {
  jar: {
    filePath: path.resolve(__dirname, 'public/holdmyitems-reforged-1.8.9-2.0.0-1.8.9.jar'),
    downloadName: 'holdmyitems-reforged-1.8.9-2.0.0-1.8.9.jar',
  },
  'jar-zip': {
    filePath: path.resolve(__dirname, 'public/holdmyitems-1.8.9-mod-jar.zip'),
    downloadName: 'holdmyitems-1.8.9-mod-jar.zip',
  },
  'src-zip': {
    filePath: path.resolve(__dirname, 'public/holdmyitems-1.8.9-forge-src.zip'),
    downloadName: 'holdmyitems-1.8.9-forge-src.zip',
  },
};

async function startServer() {
  const app = express();

  app.get('/api/download/:kind', (req, res) => {
    const kind = String(req.params.kind || '');
    const target = DOWNLOADS[kind];
    if (!target || !fs.existsSync(target.filePath)) {
      res.status(404).send('File not found');
      return;
    }

    const stat = fs.statSync(target.filePath);
    res.setHeader('Content-Type', 'application/octet-stream');
    res.setHeader(
      'Content-Disposition',
      `attachment; filename="${target.downloadName}"`
    );
    res.setHeader('Content-Length', String(stat.size));
    res.setHeader('Cache-Control', 'no-store');
    res.setHeader('X-Content-Type-Options', 'nosniff');

    const stream = fs.createReadStream(target.filePath);
    stream.pipe(res);
  });

  const isProd = process.env.NODE_ENV === 'production';
  if (!isProd) {
    const vite = await createViteServer({
      server: { middlewareMode: true },
      appType: 'spa',
    });
    app.use(vite.middlewares);
  } else {
    const distDir = path.resolve(__dirname, 'dist');
    app.use(express.static(distDir));
    app.get('*', (_req, res) => {
      res.sendFile(path.resolve(distDir, 'index.html'));
    });
  }

  app.listen(PORT, '0.0.0.0', () => {
    console.log(`Server listening on http://0.0.0.0:${PORT}`);
  });
}

startServer().catch((err) => {
  console.error('Failed to start server:', err);
  process.exit(1);
});
