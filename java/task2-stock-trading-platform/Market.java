import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

/**
 * Simulates a stock exchange market with ticker quotes and price ticks.
 */
public class Market {
    private final Map<String, Stock> stocks = new LinkedHashMap<>();
    private final Random random;

    public Market(long seed) {
        this.random = new Random(seed);
        seedDefaultStocks();
    }

    public Market() {
        this(System.currentTimeMillis());
    }

    private void seedDefaultStocks() {
        addStock(new Stock("AAPL", "Apple Inc.", 189.50));
        addStock(new Stock("GOOGL", "Alphabet Inc.", 174.20));
        addStock(new Stock("MSFT", "Microsoft Corp.", 418.75));
        addStock(new Stock("NVDA", "NVIDIA Corp.", 135.40));
        addStock(new Stock("AMZN", "Amazon.com Inc.", 196.10));
        addStock(new Stock("TSLA", "Tesla Inc.", 242.80));
    }

    public void addStock(Stock stock) {
        stocks.put(stock.getSymbol(), stock);
    }

    public Stock getStock(String symbol) {
        if (symbol == null) return null;
        return stocks.get(symbol.trim().toUpperCase());
    }

    public Collection<Stock> getAllStocks() {
        return Collections.unmodifiableCollection(stocks.values());
    }

    /**
     * Advances market prices by one simulated trading tick (-3.5% to +3.5%).
     */
    public void tick() {
        for (Stock stock : stocks.values()) {
            double pctMove = (random.nextDouble() * 0.07) - 0.035;
            double nextPrice = Math.max(1.0, stock.getCurrentPrice() * (1.0 + pctMove));
            stock.updatePrice(nextPrice);
        }
    }
}
