import express from 'express';
import { execFile } from 'node:child_process';
import fs from 'node:fs';
import os from 'node:os';
import path from 'node:path';
import { fileURLToPath } from 'node:url';
import { promisify } from 'node:util';
import { createServer as createViteServer } from 'vite';

const execFileAsync = promisify(execFile);
const __dirname = path.dirname(fileURLToPath(import.meta.url));
const STOCK_JAVA_DIR = path.resolve(__dirname, 'java', 'task2-stock-trading-platform');
const STOCK_OUT_DIR = path.join(STOCK_JAVA_DIR, 'out');
const STOCKS_DATA_DIR = path.join(os.tmpdir(), 'codealpha-stock-trading');

fs.mkdirSync(STOCKS_DATA_DIR, { recursive: true });

async function ensureCompiled(): Promise<void> {
  const mainClassFile = path.join(STOCK_OUT_DIR, 'StockTradingPlatform.class');
  if (!fs.existsSync(mainClassFile)) {
    fs.mkdirSync(STOCK_OUT_DIR, { recursive: true });
    const javaFiles = fs
      .readdirSync(STOCK_JAVA_DIR)
      .filter((f) => f.endsWith('.java'))
      .map((f) => path.join(STOCK_JAVA_DIR, f));
    await execFileAsync('javac', ['-d', STOCK_OUT_DIR, ...javaFiles], { cwd: STOCK_JAVA_DIR });
  }
}

async function callStockJava(args: string[]) {
  await ensureCompiled();
  try {
    const { stdout } = await execFileAsync(
      'java',
      ['-cp', STOCK_OUT_DIR, 'StockTradingPlatform', '--api', STOCKS_DATA_DIR, ...args],
      { timeout: 10000, maxBuffer: 1024 * 1024 }
    );
    return JSON.parse(stdout.trim());
  } catch (err: unknown) {
    const e = err as { stdout?: string; stderr?: string; message?: string };
    if (e.stdout) {
      try {
        const parsed = JSON.parse(e.stdout.trim());
        if (parsed?.error) {
          throw new Error(parsed.error);
        }
      } catch (inner) {
        if (inner instanceof Error && inner.message && !inner.message.includes('JSON')) {
          throw inner;
        }
      }
    }
    throw new Error(e.stderr || e.message || 'Java execution error');
  }
}

async function startServer() {
  await ensureCompiled();

  const app = express();
  app.use(express.json({ limit: '256kb' }));

  // Block any direct HTTP access to Java source files
  app.use('/java', (_req, res) => {
    res.status(403).json({ error: 'Source access disabled' });
  });

  app.get('/api/stocks', async (_req, res) => {
    try {
      res.json(await callStockJava(['state']));
    } catch (e) {
      res.status(400).json({ error: e instanceof Error ? e.message : 'Failed to load market' });
    }
  });

  app.post('/api/stocks/buy', async (req, res) => {
    try {
      const symbol = String(req.body?.symbol ?? '').trim();
      const quantity = String(req.body?.quantity ?? '0').trim();
      res.json(await callStockJava(['buy', symbol, quantity]));
    } catch (e) {
      res.status(400).json({ error: e instanceof Error ? e.message : 'Buy order failed' });
    }
  });

  app.post('/api/stocks/sell', async (req, res) => {
    try {
      const symbol = String(req.body?.symbol ?? '').trim();
      const quantity = String(req.body?.quantity ?? '0').trim();
      res.json(await callStockJava(['sell', symbol, quantity]));
    } catch (e) {
      res.status(400).json({ error: e instanceof Error ? e.message : 'Sell order failed' });
    }
  });

  app.post('/api/stocks/tick', async (_req, res) => {
    try {
      res.json(await callStockJava(['tick']));
    } catch (e) {
      res.status(400).json({ error: e instanceof Error ? e.message : 'Market tick failed' });
    }
  });

  app.post('/api/stocks/reset', async (_req, res) => {
    try {
      res.json(await callStockJava(['reset']));
    } catch (e) {
      res.status(400).json({ error: e instanceof Error ? e.message : 'Reset failed' });
    }
  });

  if (process.env.NODE_ENV !== 'production') {
    const vite = await createViteServer({
      server: { middlewareMode: true },
      appType: 'spa',
    });
    app.use(vite.middlewares);
  } else {
    const distPath = path.resolve(__dirname, 'dist');
    app.use(express.static(distPath));
    app.get('*', (_req, res) => {
      res.sendFile(path.join(distPath, 'index.html'));
    });
  }

  app.listen(3000, '0.0.0.0', () => {
    console.log('Stock Trading Platform listening on http://0.0.0.0:3000');
  });
}

startServer();
