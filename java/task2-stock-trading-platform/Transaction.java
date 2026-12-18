import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * Immutable ledger record of a buy or sell trade.
 */
public class Transaction {
    public enum Type { BUY, SELL }

    private final String id;
    private final Type type;
    private final String symbol;
    private final int quantity;
    private final double pricePerShare;
    private final String timestamp;

    public Transaction(String id, Type type, String symbol, int quantity, double pricePerShare) {
        this(id, type, symbol, quantity, pricePerShare,
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
    }

    public Transaction(String id, Type type, String symbol, int quantity, double pricePerShare, String timestamp) {
        this.id = id;
        this.type = type;
        this.symbol = symbol.toUpperCase();
        this.quantity = quantity;
        this.pricePerShare = pricePerShare;
        this.timestamp = timestamp;
    }

    public String getId() { return id; }
    public Type getType() { return type; }
    public String getSymbol() { return symbol; }
    public int getQuantity() { return quantity; }
    public double getPricePerShare() { return pricePerShare; }
    public double getTotalAmount() { return quantity * pricePerShare; }
    public String getTimestamp() { return timestamp; }

    public String toCsv() {
        return String.join(",", id, type.name(), symbol,
                String.valueOf(quantity), String.format(Locale.US, "%.2f", pricePerShare), timestamp);
    }

    public static Transaction fromCsv(String line) {
        String[] p = line.split(",");
        return new Transaction(
                p[0],
                Type.valueOf(p[1]),
                p[2],
                Integer.parseInt(p[3]),
                Double.parseDouble(p[4]),
                p[5]
        );
    }

    @Override
    public String toString() {
        return String.format("%-8s %-4s %-6s x%-4d @ $%8.2f = $%10.2f (%s)",
                id, type, symbol, quantity, pricePerShare, getTotalAmount(), timestamp);
    }
}
