import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Represents a tradable equity with historical price ticks.
 */
public class Stock {
    private final String symbol;
    private final String companyName;
    private double currentPrice;
    private final List<Double> priceHistory;

    public Stock(String symbol, String companyName, double initialPrice) {
        if (symbol == null || symbol.isBlank()) {
            throw new IllegalArgumentException("Symbol cannot be blank.");
        }
        if (initialPrice <= 0) {
            throw new IllegalArgumentException("Initial price must be positive.");
        }
        this.symbol = symbol.trim().toUpperCase();
        this.companyName = companyName.trim();
        this.currentPrice = initialPrice;
        this.priceHistory = new ArrayList<>();
        this.priceHistory.add(initialPrice);
    }

    public String getSymbol() {
        return symbol;
    }

    public String getCompanyName() {
        return companyName;
    }

    public double getCurrentPrice() {
        return currentPrice;
    }

    public void updatePrice(double newPrice) {
        if (newPrice <= 0) {
            throw new IllegalArgumentException("Price must remain positive.");
        }
        this.currentPrice = Math.round(newPrice * 100.0) / 100.0;
        this.priceHistory.add(this.currentPrice);
    }

    public double getPreviousPrice() {
        if (priceHistory.size() < 2) {
            return currentPrice;
        }
        return priceHistory.get(priceHistory.size() - 2);
    }

    public double getChangePercent() {
        double prev = getPreviousPrice();
        if (prev == 0) return 0.0;
        return ((currentPrice - prev) / prev) * 100.0;
    }

    public List<Double> getPriceHistory() {
        return Collections.unmodifiableList(priceHistory);
    }
}
