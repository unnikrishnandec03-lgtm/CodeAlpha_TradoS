import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Manages cash balance, equity holdings, performance snapshots over time, and File I/O persistence.
 */
public class Portfolio {
    private final String ownerName;
    private final double initialDeposit;
    private double cashBalance;
    private final Map<String, Integer> holdings = new LinkedHashMap<>();
    private final Map<String, Double> avgCostBasis = new LinkedHashMap<>();
    private final List<Transaction> transactions = new ArrayList<>();
    private final List<Double> valueHistory = new ArrayList<>();
    private int txSequence = 1;

    public Portfolio(String ownerName, double initialDeposit) {
        if (ownerName == null || ownerName.isBlank()) {
            throw new IllegalArgumentException("Owner name cannot be blank.");
        }
        if (initialDeposit < 0) {
            throw new IllegalArgumentException("Initial deposit cannot be negative.");
        }
        this.ownerName = ownerName.trim();
        this.initialDeposit = initialDeposit;
        this.cashBalance = initialDeposit;
        this.valueHistory.add(initialDeposit);
    }

    public String getOwnerName() { return ownerName; }
    public double getInitialDeposit() { return initialDeposit; }
    public double getCashBalance() { return cashBalance; }
    public Map<String, Integer> getHoldings() { return Collections.unmodifiableMap(holdings); }
    public List<Transaction> getTransactions() { return Collections.unmodifiableList(transactions); }
    public List<Double> getValueHistory() { return Collections.unmodifiableList(valueHistory); }

    public int getShares(String symbol) {
        return holdings.getOrDefault(symbol.toUpperCase(), 0);
    }

    public double getAverageCost(String symbol) {
        return avgCostBasis.getOrDefault(symbol.toUpperCase(), 0.0);
    }

    public Transaction buy(Stock stock, int quantity) {
        if (stock == null) throw new IllegalArgumentException("Stock cannot be null.");
        if (quantity <= 0) throw new IllegalArgumentException("Quantity must be positive.");
        double cost = stock.getCurrentPrice() * quantity;
        if (cost > cashBalance + 1e-6) {
            throw new IllegalStateException(
                    String.format("Insufficient funds: need $%.2f, available $%.2f", cost, cashBalance));
        }

        String sym = stock.getSymbol();
        int existingQty = holdings.getOrDefault(sym, 0);
        double existingBasis = avgCostBasis.getOrDefault(sym, 0.0);
        double newAvgBasis = ((existingQty * existingBasis) + cost) / (existingQty + quantity);

        cashBalance -= cost;
        holdings.put(sym, existingQty + quantity);
        avgCostBasis.put(sym, newAvgBasis);

        Transaction tx = new Transaction("TX-" + String.format("%04d", txSequence++),
                Transaction.Type.BUY, sym, quantity, stock.getCurrentPrice());
        transactions.add(tx);
        return tx;
    }

    public Transaction sell(Stock stock, int quantity) {
        if (stock == null) throw new IllegalArgumentException("Stock cannot be null.");
        if (quantity <= 0) throw new IllegalArgumentException("Quantity must be positive.");
        String sym = stock.getSymbol();
        int owned = holdings.getOrDefault(sym, 0);
        if (quantity > owned) {
            throw new IllegalStateException(
                    String.format("Insufficient shares of %s: requested %d, owned %d", sym, quantity, owned));
        }

        double proceeds = stock.getCurrentPrice() * quantity;
        cashBalance += proceeds;
        int remaining = owned - quantity;
        if (remaining == 0) {
            holdings.remove(sym);
            avgCostBasis.remove(sym);
        } else {
            holdings.put(sym, remaining);
        }

        Transaction tx = new Transaction("TX-" + String.format("%04d", txSequence++),
                Transaction.Type.SELL, sym, quantity, stock.getCurrentPrice());
        transactions.add(tx);
        return tx;
    }

    public double getHoldingsMarketValue(Market market) {
        double total = 0.0;
        for (Map.Entry<String, Integer> entry : holdings.entrySet()) {
            Stock stock = market.getStock(entry.getKey());
            if (stock != null) {
                total += stock.getCurrentPrice() * entry.getValue();
            }
        }
        return total;
    }

    public double getTotalPortfolioValue(Market market) {
        return cashBalance + getHoldingsMarketValue(market);
    }

    public double getTotalReturnPercent(Market market) {
        if (initialDeposit == 0) return 0.0;
        return ((getTotalPortfolioValue(market) - initialDeposit) / initialDeposit) * 100.0;
    }

    public void recordSnapshot(Market market) {
        valueHistory.add(Math.round(getTotalPortfolioValue(market) * 100.0) / 100.0);
    }

    public void saveToFile(File file) throws IOException {
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(file))) {
            writer.write("META|" + ownerName + "|" + initialDeposit + "|" + cashBalance + "|" + txSequence);
            writer.newLine();
            for (Map.Entry<String, Integer> e : holdings.entrySet()) {
                double basis = avgCostBasis.getOrDefault(e.getKey(), 0.0);
                writer.write("HOLDING|" + e.getKey() + "|" + e.getValue() + "|" + basis);
                writer.newLine();
            }
            for (Transaction tx : transactions) {
                writer.write("TX|" + tx.toCsv());
                writer.newLine();
            }
            StringBuilder hist = new StringBuilder("HISTORY");
            for (Double val : valueHistory) {
                hist.append("|").append(val);
            }
            writer.write(hist.toString());
            writer.newLine();
        }
    }

    public static Portfolio loadFromFile(File file) throws IOException {
        Portfolio portfolio = null;
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.startsWith("META|")) {
                    String[] p = line.split("\\|");
                    portfolio = new Portfolio(p[1], Double.parseDouble(p[2]));
                    portfolio.cashBalance = Double.parseDouble(p[3]);
                    portfolio.txSequence = Integer.parseInt(p[4]);
                    portfolio.valueHistory.clear();
                } else if (portfolio != null && line.startsWith("HOLDING|")) {
                    String[] p = line.split("\\|");
                    portfolio.holdings.put(p[1], Integer.parseInt(p[2]));
                    portfolio.avgCostBasis.put(p[1], Double.parseDouble(p[3]));
                } else if (portfolio != null && line.startsWith("TX|")) {
                    portfolio.transactions.add(Transaction.fromCsv(line.substring(3)));
                } else if (portfolio != null && line.startsWith("HISTORY")) {
                    String[] p = line.split("\\|");
                    for (int i = 1; i < p.length; i++) {
                        portfolio.valueHistory.add(Double.parseDouble(p[i]));
                    }
                }
            }
        }
        if (portfolio == null) {
            throw new IOException("Invalid portfolio file format.");
        }
        return portfolio;
    }
}
