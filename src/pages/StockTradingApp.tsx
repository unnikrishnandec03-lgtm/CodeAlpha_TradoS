import { useCallback, useEffect, useState } from 'react';
import { RefreshCw, RotateCcw, TrendingDown, TrendingUp } from 'lucide-react';

interface StockQuote {
  symbol: string;
  companyName: string;
  price: number;
  changePercent: number;
}

interface Holding {
  symbol: string;
  shares: number;
  avgCost: number;
  marketPrice: number;
  marketValue: number;
  unrealizedPnl: number;
}

interface TradeTx {
  id: string;
  type: 'BUY' | 'SELL';
  symbol: string;
  quantity: number;
  pricePerShare: number;
  totalAmount: number;
  timestamp: string;
}

interface MarketState {
  message: string;
  userId: string;
  ownerName: string;
  initialDeposit: number;
  cashBalance: number;
  holdingsValue: number;
  totalEquity: number;
  netPnl: number;
  returnPercent: number;
  stocks: StockQuote[];
  holdings: Holding[];
  transactions: TradeTx[];
  valueHistory: number[];
}

function PortfolioChart({ values }: { values: number[] }) {
  if (values.length < 2) {
    return (
      <div className="h-32 flex items-center justify-center text-xs text-slate-500">
        Execute a trade or click Next Market Tick to plot portfolio performance over time.
      </div>
    );
  }
  const width = 640;
  const height = 140;
  const padX = 12;
  const padY = 14;
  const minVal = Math.min(...values);
  const maxVal = Math.max(...values);
  const span = Math.max(1, maxVal - minVal);

  const points = values
    .map((val, i) => {
      const x = padX + (i / (values.length - 1)) * (width - padX * 2);
      const y = height - padY - ((val - minVal) / span) * (height - padY * 2);
      return `${x.toFixed(1)},${y.toFixed(1)}`;
    })
    .join(' ');

  const rising = values[values.length - 1] >= values[0];
  const strokeColor = rising ? '#16a34a' : '#dc2626';

  return (
    <div className="space-y-2">
      <svg viewBox={`0 0 ${width} ${height}`} className="w-full h-36 overflow-visible">
        <polyline
          fill="none"
          stroke={strokeColor}
          strokeWidth="2.2"
          strokeLinejoin="round"
          strokeLinecap="round"
          points={points}
        />
      </svg>
      <div className="flex items-center justify-between text-xs font-mono tabular-nums text-slate-500">
        <span>Start: ${values[0].toLocaleString(undefined, { minimumFractionDigits: 2 })}</span>
        <span>Low: ${minVal.toLocaleString(undefined, { minimumFractionDigits: 2 })}</span>
        <span>High: ${maxVal.toLocaleString(undefined, { minimumFractionDigits: 2 })}</span>
        <span>Current: ${values[values.length - 1].toLocaleString(undefined, { minimumFractionDigits: 2 })}</span>
      </div>
    </div>
  );
}

export function StockTradingApp() {
  const [state, setState] = useState<MarketState | null>(null);
  const [loading, setLoading] = useState(true);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [notice, setNotice] = useState<string | null>(null);

  const [symbol, setSymbol] = useState('AAPL');
  const [quantity, setQuantity] = useState('5');

  const loadMarket = useCallback(async () => {
    try {
      const res = await fetch('/api/stocks');
      const json = await res.json();
      if (!res.ok) throw new Error(json.error || 'Failed to load market');
      setState(json);
      setError(null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Failed to load market');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    document.title = 'Stock Trading Platform';
    loadMarket();
  }, [loadMarket]);

  const runAction = async (url: string, body?: Record<string, unknown>) => {
    setBusy(true);
    setError(null);
    try {
      const res = await fetch(url, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: body ? JSON.stringify(body) : undefined,
      });
      const json = await res.json();
      if (!res.ok) throw new Error(json.error || 'Trade action failed');
      setState(json);
      setNotice(json.message || null);
    } catch (e) {
      setError(e instanceof Error ? e.message : 'Trade action failed');
    } finally {
      setBusy(false);
    }
  };

  return (
    <div className="min-h-screen bg-slate-50 text-slate-900 flex flex-col">
      <header className="bg-white border-b border-slate-200 px-6 h-16 flex items-center justify-between gap-6">
        <span className="text-base font-bold tracking-tight text-slate-900 whitespace-nowrap shrink-0">
          Stock Trading Platform
        </span>

        <div className="flex items-center gap-2 shrink-0">
          <button
            type="button"
            disabled={busy}
            onClick={() => runAction('/api/stocks/tick')}
            className="inline-flex items-center gap-1.5 px-3.5 py-2 text-xs font-semibold text-white bg-slate-900 hover:bg-slate-800 disabled:opacity-50 rounded-md whitespace-nowrap shrink-0"
          >
            <RefreshCw className="w-3.5 h-3.5" />
            Next Market Tick
          </button>
          <button
            type="button"
            disabled={busy}
            onClick={() => runAction('/api/stocks/reset')}
            className="inline-flex items-center gap-1.5 px-3 py-2 text-xs font-medium text-slate-700 bg-white border border-slate-200 hover:bg-slate-50 rounded-md whitespace-nowrap shrink-0"
          >
            <RotateCcw className="w-3.5 h-3.5" />
            Reset Portfolio
          </button>
        </div>
      </header>

      {loading ? (
        <main className="max-w-5xl w-full mx-auto px-6 py-8 space-y-4">
          <div className="h-24 bg-white border border-slate-200 rounded-lg animate-pulse" />
          <div className="h-64 bg-white border border-slate-200 rounded-lg animate-pulse" />
        </main>
      ) : (
        <main className="max-w-5xl w-full mx-auto px-6 py-8 space-y-6">
          <div className="flex flex-wrap items-end justify-between gap-4">
            <div>
              <h1 className="text-2xl font-bold text-slate-900">Market &amp; Portfolio</h1>
              <p className="text-sm text-slate-600 mt-1">
                Simulate market price ticks, execute buy and sell orders, and track portfolio performance over time.
              </p>
            </div>
            {state && (
              <div className="text-xs text-slate-500 font-mono">
                Account: {state.ownerName} · {state.userId}
              </div>
            )}
          </div>

          {error && (
            <div className="px-4 py-3 text-sm text-red-700 bg-red-50 border border-red-200 rounded-lg">
              {error}
            </div>
          )}
          {notice && !error && (
            <div className="px-4 py-3 text-sm text-slate-700 bg-white border border-slate-200 rounded-lg">
              {notice}
            </div>
          )}

          {/* Portfolio KPIs */}
          <div className="grid grid-cols-2 sm:grid-cols-4 gap-4">
            <div className="bg-white border border-slate-200 rounded-lg p-4">
              <div className="text-xs text-slate-500">Total Equity</div>
              <div className="text-2xl font-bold font-mono tabular-nums text-slate-900 mt-1">
                ${(state?.totalEquity ?? 0).toLocaleString(undefined, { minimumFractionDigits: 2 })}
              </div>
            </div>
            <div className="bg-white border border-slate-200 rounded-lg p-4">
              <div className="text-xs text-slate-500">Cash Available</div>
              <div className="text-2xl font-bold font-mono tabular-nums text-slate-900 mt-1">
                ${(state?.cashBalance ?? 0).toLocaleString(undefined, { minimumFractionDigits: 2 })}
              </div>
            </div>
            <div className="bg-white border border-slate-200 rounded-lg p-4">
              <div className="text-xs text-slate-500">Holdings Value</div>
              <div className="text-2xl font-bold font-mono tabular-nums text-slate-900 mt-1">
                ${(state?.holdingsValue ?? 0).toLocaleString(undefined, { minimumFractionDigits: 2 })}
              </div>
            </div>
            <div className="bg-white border border-slate-200 rounded-lg p-4">
              <div className="text-xs text-slate-500">Net P&amp;L</div>
              <div
                className={`text-2xl font-bold font-mono tabular-nums mt-1 ${
                  (state?.netPnl ?? 0) >= 0 ? 'text-emerald-700' : 'text-red-700'
                }`}
              >
                {(state?.netPnl ?? 0) >= 0 ? '+' : '-'}${Math.abs(state?.netPnl ?? 0).toFixed(2)} ({(state?.returnPercent ?? 0) >= 0 ? '+' : ''}{(state?.returnPercent ?? 0).toFixed(2)}%)
              </div>
            </div>
          </div>

          {/* Performance Over Time Chart */}
          <section className="bg-white border border-slate-200 rounded-lg p-5 space-y-3">
            <div className="flex items-center justify-between">
              <h2 className="text-sm font-semibold text-slate-900">Portfolio Performance Over Time</h2>
              <span className="text-xs font-mono tabular-nums text-slate-500">
                {state?.valueHistory.length ?? 0} snapshot{(state?.valueHistory.length ?? 0) === 1 ? '' : 's'}
              </span>
            </div>
            <PortfolioChart values={state?.valueHistory ?? []} />
          </section>

          {/* Trade Order Bar + Market Table */}
          <div className="grid grid-cols-1 lg:grid-cols-3 gap-6 items-start">
            <section className="lg:col-span-2 bg-white border border-slate-200 rounded-lg overflow-hidden">
              <div className="px-5 py-3.5 border-b border-slate-200">
                <h2 className="text-sm font-semibold text-slate-900">Market Quotes</h2>
              </div>
              <table className="w-full text-left border-collapse">
                <thead>
                  <tr className="border-b border-slate-200 bg-slate-50 text-xs font-semibold text-slate-600">
                    <th className="py-2.5 px-4">Symbol</th>
                    <th className="py-2.5 px-4">Company</th>
                    <th className="py-2.5 px-4 text-right">Price</th>
                    <th className="py-2.5 px-4 text-right">Tick Change</th>
                    <th className="py-2.5 px-4 text-right">Action</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100 text-sm">
                  {state?.stocks.map((st) => (
                    <tr key={st.symbol} className="hover:bg-slate-50">
                      <td className="py-2.5 px-4 font-mono font-semibold text-slate-900">{st.symbol}</td>
                      <td className="py-2.5 px-4 text-slate-700">{st.companyName}</td>
                      <td className="py-2.5 px-4 text-right font-mono tabular-nums text-slate-900">
                        ${st.price.toFixed(2)}
                      </td>
                      <td
                        className={`py-2.5 px-4 text-right font-mono tabular-nums ${
                          st.changePercent >= 0 ? 'text-emerald-700' : 'text-red-700'
                        }`}
                      >
                        <span className="inline-flex items-center gap-1">
                          {st.changePercent >= 0 ? (
                            <TrendingUp className="w-3.5 h-3.5" />
                          ) : (
                            <TrendingDown className="w-3.5 h-3.5" />
                          )}
                          {st.changePercent >= 0 ? '+' : ''}
                          {st.changePercent.toFixed(2)}%
                        </span>
                      </td>
                      <td className="py-2.5 px-4 text-right">
                        <button
                          type="button"
                          onClick={() => setSymbol(st.symbol)}
                          className="text-xs font-medium text-slate-700 hover:text-slate-900 underline"
                        >
                          Select
                        </button>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </section>

            <section className="bg-white border border-slate-200 rounded-lg p-5 space-y-4">
              <h2 className="text-sm font-semibold text-slate-900">Place Order</h2>
              <div className="space-y-3">
                <div>
                  <label className="block text-xs font-medium text-slate-600 mb-1">Ticker</label>
                  <select
                    value={symbol}
                    onChange={(e) => setSymbol(e.target.value)}
                    className="w-full px-3 py-2 text-sm font-mono bg-white border border-slate-200 rounded-md"
                  >
                    {state?.stocks.map((s) => (
                      <option key={s.symbol} value={s.symbol}>
                        {s.symbol} — ${s.price.toFixed(2)}
                      </option>
                    ))}
                  </select>
                </div>
                <div>
                  <label className="block text-xs font-medium text-slate-600 mb-1">Shares</label>
                  <input
                    type="number"
                    min="1"
                    value={quantity}
                    onChange={(e) => setQuantity(e.target.value)}
                    className="w-full px-3 py-2 text-sm font-mono bg-white border border-slate-200 rounded-md"
                  />
                </div>
                <div className="grid grid-cols-2 gap-2 pt-1">
                  <button
                    type="button"
                    disabled={busy}
                    onClick={() => runAction('/api/stocks/buy', { symbol, quantity })}
                    className="py-2 px-3 text-sm font-medium text-white bg-slate-900 hover:bg-slate-800 disabled:opacity-50 rounded-md"
                  >
                    Buy
                  </button>
                  <button
                    type="button"
                    disabled={busy}
                    onClick={() => runAction('/api/stocks/sell', { symbol, quantity })}
                    className="py-2 px-3 text-sm font-medium text-slate-900 bg-slate-100 hover:bg-slate-200 disabled:opacity-50 rounded-md"
                  >
                    Sell
                  </button>
                </div>
              </div>
            </section>
          </div>

          {/* Holdings & Transactions */}
          <div className="grid grid-cols-1 lg:grid-cols-2 gap-6 items-start">
            <section className="bg-white border border-slate-200 rounded-lg overflow-hidden">
              <div className="px-5 py-3.5 border-b border-slate-200">
                <h2 className="text-sm font-semibold text-slate-900">Your Holdings</h2>
              </div>
              {!state || state.holdings.length === 0 ? (
                <div className="p-6 text-sm text-slate-500 text-center">No active stock positions.</div>
              ) : (
                <table className="w-full text-left border-collapse">
                  <thead>
                    <tr className="border-b border-slate-200 bg-slate-50 text-xs font-semibold text-slate-600">
                      <th className="py-2.5 px-4">Symbol</th>
                      <th className="py-2.5 px-4 text-right">Shares</th>
                      <th className="py-2.5 px-4 text-right">Avg Cost</th>
                      <th className="py-2.5 px-4 text-right">Unrealized P&amp;L</th>
                    </tr>
                  </thead>
                  <tbody className="divide-y divide-slate-100 text-sm">
                    {state.holdings.map((h) => (
                      <tr key={h.symbol}>
                        <td className="py-2.5 px-4 font-mono font-semibold text-slate-900">{h.symbol}</td>
                        <td className="py-2.5 px-4 text-right font-mono tabular-nums">{h.shares}</td>
                        <td className="py-2.5 px-4 text-right font-mono tabular-nums">${h.avgCost.toFixed(2)}</td>
                        <td
                          className={`py-2.5 px-4 text-right font-mono tabular-nums ${
                            h.unrealizedPnl >= 0 ? 'text-emerald-700' : 'text-red-700'
                          }`}
                        >
                          {h.unrealizedPnl >= 0 ? '+' : '-'}${Math.abs(h.unrealizedPnl).toFixed(2)}
                        </td>
                      </tr>
                    ))}
                  </tbody>
                </table>
              )}
            </section>

            <section className="bg-white border border-slate-200 rounded-lg overflow-hidden">
              <div className="px-5 py-3.5 border-b border-slate-200">
                <h2 className="text-sm font-semibold text-slate-900">Recent Transactions</h2>
              </div>
              {!state || state.transactions.length === 0 ? (
                <div className="p-6 text-sm text-slate-500 text-center">No trades executed yet.</div>
              ) : (
                <div className="divide-y divide-slate-100 max-h-64 overflow-y-auto">
                  {state.transactions.map((tx) => (
                    <div key={tx.id} className="px-4 py-2.5 flex items-center justify-between text-xs">
                      <div>
                        <span className="font-mono font-semibold text-slate-900">
                          {tx.type} {tx.quantity} {tx.symbol}
                        </span>
                        <span className="text-slate-500 ml-2">@ ${tx.pricePerShare.toFixed(2)}</span>
                      </div>
                      <span className="font-mono tabular-nums font-medium text-slate-900">
                        ${tx.totalAmount.toFixed(2)}
                      </span>
                    </div>
                  ))}
                </div>
              )}
            </section>
          </div>
        </main>
      )}
    </div>
  );
}
