import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Scanner;

/**
 * Stock Trading Platform
 * Console application supporting market data display, buy/sell execution,
 * portfolio performance tracking over time, User/Stock/Transaction OOP, File I/O persistence, and JSON API mode.
 */
public class StockTradingPlatform {
    private static final String DEFAULT_SAVE_FILE = "portfolio_data.txt";

    public static void printMarketData(Market market) {
        System.out.println("\n=== LIVE MARKET DATA ===");
        System.out.printf("%-8s %-20s %12s %10s%n", "Symbol", "Company", "Price", "Change");
        System.out.println("------------------------------------------------------");
        for (Stock s : market.getAllStocks()) {
            System.out.printf("%-8s %-20s $%11.2f %+9.2f%%%n",
                    s.getSymbol(), s.getCompanyName(), s.getCurrentPrice(), s.getChangePercent());
        }
    }

    public static void printPortfolioSummary(User user, Market market) {
        Portfolio portfolio = user.getPortfolio();
        double holdingsValue = portfolio.getHoldingsMarketValue(market);
        double totalValue = portfolio.getTotalPortfolioValue(market);
        double totalReturn = totalValue - portfolio.getInitialDeposit();
        double returnPct = portfolio.getTotalReturnPercent(market);

        System.out.println("\n=== PORTFOLIO PERFORMANCE (" + user.getFullName() + " [" + user.getUserId() + "]) ===");
        System.out.printf("Cash Balance    : $%.2f%n", portfolio.getCashBalance());
        System.out.printf("Holdings Value  : $%.2f%n", holdingsValue);
        System.out.printf("Total Equity    : $%.2f%n", totalValue);
        System.out.printf("Net P&L         : %s (%+.2f%%)%n", formatSignedCurrency(totalReturn), returnPct);

        if (portfolio.getHoldings().isEmpty()) {
            System.out.println("Positions       : None");
        } else {
            System.out.printf("%-8s %8s %12s %12s %12s%n",
                    "Symbol", "Shares", "Avg Cost", "Market", "Unrealized");
            System.out.println("--------------------------------------------------------");
            for (Map.Entry<String, Integer> entry : portfolio.getHoldings().entrySet()) {
                String sym = entry.getKey();
                int qty = entry.getValue();
                double avg = portfolio.getAverageCost(sym);
                Stock st = market.getStock(sym);
                double mkt = st != null ? st.getCurrentPrice() : avg;
                double pnl = (mkt - avg) * qty;
                System.out.printf("%-8s %8d $%11.2f $%11.2f %12s%n",
                        sym, qty, avg, mkt, formatSignedCurrency(pnl));
            }
        }
        System.out.println("Value Timeline  : " + portfolio.getValueHistory());
    }

    private static String formatSignedCurrency(double amount) {
        return String.format("%s$%.2f", amount >= 0 ? "+" : "-", Math.abs(amount));
    }

    private static String jsonEscape(String s) {
        if (s == null) return "";
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "");
    }

    private static void saveMarketPrices(Market market, File file) throws IOException {
        try (BufferedWriter w = new BufferedWriter(new FileWriter(file))) {
            for (Stock s : market.getAllStocks()) {
                w.write(s.getSymbol() + "|" + s.getCurrentPrice() + "|" + s.getPreviousPrice());
                w.newLine();
            }
        }
    }

    private static void loadMarketPrices(Market market, File file) throws IOException {
        if (!file.exists()) return;
        try (BufferedReader r = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = r.readLine()) != null) {
                if (line.isBlank()) continue;
                String[] p = line.split("\\|");
                Stock st = market.getStock(p[0]);
                if (st != null && p.length >= 2) {
                    if (p.length >= 3) {
                        st.updatePrice(Double.parseDouble(p[2]));
                    }
                    st.updatePrice(Double.parseDouble(p[1]));
                }
            }
        }
    }

    private static String toJson(User user, Market market, String message) {
        Portfolio portfolio = user.getPortfolio();
        double holdingsVal = portfolio.getHoldingsMarketValue(market);
        double totalVal = portfolio.getTotalPortfolioValue(market);
        double netPnl = totalVal - portfolio.getInitialDeposit();
        double returnPct = portfolio.getTotalReturnPercent(market);

        StringBuilder sb = new StringBuilder();
        sb.append("{");
        sb.append("\"message\":\"").append(jsonEscape(message)).append("\",");
        sb.append("\"userId\":\"").append(jsonEscape(user.getUserId())).append("\",");
        sb.append("\"ownerName\":\"").append(jsonEscape(user.getFullName())).append("\",");
        sb.append("\"initialDeposit\":").append(String.format(Locale.US, "%.2f", portfolio.getInitialDeposit())).append(",");
        sb.append("\"cashBalance\":").append(String.format(Locale.US, "%.2f", portfolio.getCashBalance())).append(",");
        sb.append("\"holdingsValue\":").append(String.format(Locale.US, "%.2f", holdingsVal)).append(",");
        sb.append("\"totalEquity\":").append(String.format(Locale.US, "%.2f", totalVal)).append(",");
        sb.append("\"netPnl\":").append(String.format(Locale.US, "%.2f", netPnl)).append(",");
        sb.append("\"returnPercent\":").append(String.format(Locale.US, "%.2f", returnPct)).append(",");

        sb.append("\"stocks\":[");
        int sIdx = 0;
        for (Stock s : market.getAllStocks()) {
            if (sIdx++ > 0) sb.append(",");
            sb.append("{")
              .append("\"symbol\":\"").append(jsonEscape(s.getSymbol())).append("\",")
              .append("\"companyName\":\"").append(jsonEscape(s.getCompanyName())).append("\",")
              .append("\"price\":").append(String.format(Locale.US, "%.2f", s.getCurrentPrice())).append(",")
              .append("\"changePercent\":").append(String.format(Locale.US, "%.2f", s.getChangePercent()))
              .append("}");
        }
        sb.append("],");

        sb.append("\"holdings\":[");
        int hIdx = 0;
        for (Map.Entry<String, Integer> e : portfolio.getHoldings().entrySet()) {
            if (hIdx++ > 0) sb.append(",");
            String sym = e.getKey();
            int qty = e.getValue();
            double avg = portfolio.getAverageCost(sym);
            Stock st = market.getStock(sym);
            double mkt = st != null ? st.getCurrentPrice() : avg;
            double pnl = (mkt - avg) * qty;
            sb.append("{")
              .append("\"symbol\":\"").append(jsonEscape(sym)).append("\",")
              .append("\"shares\":").append(qty).append(",")
              .append("\"avgCost\":").append(String.format(Locale.US, "%.2f", avg)).append(",")
              .append("\"marketPrice\":").append(String.format(Locale.US, "%.2f", mkt)).append(",")
              .append("\"marketValue\":").append(String.format(Locale.US, "%.2f", mkt * qty)).append(",")
              .append("\"unrealizedPnl\":").append(String.format(Locale.US, "%.2f", pnl))
              .append("}");
        }
        sb.append("],");

        sb.append("\"transactions\":[");
        List<Transaction> txs = portfolio.getTransactions();
        for (int i = txs.size() - 1; i >= 0; i--) {
            Transaction tx = txs.get(i);
            if (i < txs.size() - 1) sb.append(",");
            sb.append("{")
              .append("\"id\":\"").append(jsonEscape(tx.getId())).append("\",")
              .append("\"type\":\"").append(tx.getType().name()).append("\",")
              .append("\"symbol\":\"").append(jsonEscape(tx.getSymbol())).append("\",")
              .append("\"quantity\":").append(tx.getQuantity()).append(",")
              .append("\"pricePerShare\":").append(String.format(Locale.US, "%.2f", tx.getPricePerShare())).append(",")
              .append("\"totalAmount\":").append(String.format(Locale.US, "%.2f", tx.getTotalAmount())).append(",")
              .append("\"timestamp\":\"").append(jsonEscape(tx.getTimestamp())).append("\"")
              .append("}");
        }
        sb.append("],");

        sb.append("\"valueHistory\":[");
        List<Double> hist = portfolio.getValueHistory();
        for (int i = 0; i < hist.size(); i++) {
            if (i > 0) sb.append(",");
            sb.append(String.format(Locale.US, "%.2f", hist.get(i)));
        }
        sb.append("]}");
        return sb.toString();
    }

    public static void runDemoSimulation() {
        Market market = new Market(42L);
        User user = new User("USR-101", "Alex Mercer", 10000.00);
        Portfolio portfolio = user.getPortfolio();

        printMarketData(market);
        System.out.println("\nExecuting initial trades...");
        System.out.println(" -> " + portfolio.buy(market.getStock("AAPL"), 15));
        System.out.println(" -> " + portfolio.buy(market.getStock("NVDA"), 20));
        portfolio.recordSnapshot(market);

        market.tick();
        portfolio.recordSnapshot(market);
        market.tick();
        System.out.println("\nAfter 2 market ticks, selling 5 shares of AAPL and buying 5 MSFT...");
        System.out.println(" -> " + portfolio.sell(market.getStock("AAPL"), 5));
        System.out.println(" -> " + portfolio.buy(market.getStock("MSFT"), 5));
        portfolio.recordSnapshot(market);

        printMarketData(market);
        printPortfolioSummary(user, market);
    }

    public static void main(String[] args) {
        if (args.length >= 3 && "--api".equals(args[0])) {
            String baseDir = args[1];
            String action = args[2];
            File portfolioFile = new File(baseDir, "portfolio.txt");
            File marketFile = new File(baseDir, "market.txt");

            try {
                Market market = new Market();
                User user;
                if (portfolioFile.exists()) {
                    user = new User("USR-101", Portfolio.loadFromFile(portfolioFile));
                    loadMarketPrices(market, marketFile);
                } else {
                    user = new User("USR-101", "Alex Mercer", 25000.00);
                    Portfolio p = user.getPortfolio();
                    p.buy(market.getStock("AAPL"), 12);
                    p.buy(market.getStock("NVDA"), 15);
                    p.recordSnapshot(market);
                    p.saveToFile(portfolioFile);
                    saveMarketPrices(market, marketFile);
                }

                Portfolio portfolio = user.getPortfolio();
                String message = "Market data synced.";
                switch (action) {
                    case "state":
                        break;
                    case "buy": {
                        String sym = args.length > 3 ? args[3] : "";
                        int qty = Integer.parseInt(args.length > 4 ? args[4] : "0");
                        Stock stock = market.getStock(sym);
                        if (stock == null) throw new IllegalArgumentException("Unknown stock symbol: " + sym);
                        Transaction tx = portfolio.buy(stock, qty);
                        portfolio.recordSnapshot(market);
                        portfolio.saveToFile(portfolioFile);
                        message = "Bought " + tx.getQuantity() + " " + tx.getSymbol() + " @ $" + String.format(Locale.US, "%.2f", tx.getPricePerShare());
                        break;
                    }
                    case "sell": {
                        String sym = args.length > 3 ? args[3] : "";
                        int qty = Integer.parseInt(args.length > 4 ? args[4] : "0");
                        Stock stock = market.getStock(sym);
                        if (stock == null) throw new IllegalArgumentException("Unknown stock symbol: " + sym);
                        Transaction tx = portfolio.sell(stock, qty);
                        portfolio.recordSnapshot(market);
                        portfolio.saveToFile(portfolioFile);
                        message = "Sold " + tx.getQuantity() + " " + tx.getSymbol() + " @ $" + String.format(Locale.US, "%.2f", tx.getPricePerShare());
                        break;
                    }
                    case "tick": {
                        market.tick();
                        portfolio.recordSnapshot(market);
                        portfolio.saveToFile(portfolioFile);
                        saveMarketPrices(market, marketFile);
                        message = "Simulated market price tick.";
                        break;
                    }
                    case "reset": {
                        market = new Market();
                        user = new User("USR-101", "Alex Mercer", 25000.00);
                        portfolio = user.getPortfolio();
                        portfolio.saveToFile(portfolioFile);
                        saveMarketPrices(market, marketFile);
                        message = "Portfolio reset to $25,000.00 cash.";
                        break;
                    }
                    default:
                        throw new IllegalArgumentException("Unknown action: " + action);
                }
                System.out.println(toJson(user, market, message));
            } catch (Exception e) {
                System.out.println("{\"error\":\"" + jsonEscape(e.getMessage()) + "\"}");
                System.exit(1);
            }
            return;
        }

        if (args.length > 0 && "--demo".equals(args[0])) {
            runDemoSimulation();
            return;
        }

        Market market = new Market();
        File saveFile = new File(DEFAULT_SAVE_FILE);
        User user = new User("USR-101", "Trader", 25000.00);
        if (saveFile.exists()) {
            try {
                user = new User("USR-101", Portfolio.loadFromFile(saveFile));
                System.out.println("Loaded saved portfolio from " + DEFAULT_SAVE_FILE);
            } catch (IOException ignored) {
                // Start fresh if save file cannot be parsed
            }
        }
        Portfolio portfolio = user.getPortfolio();

        Scanner scanner = new Scanner(System.in);
        System.out.println("=== Stock Trading Platform ===");
        boolean running = true;
        while (running) {
            System.out.println("\n1. View Market Data");
            System.out.println("2. Buy Stock");
            System.out.println("3. Sell Stock");
            System.out.println("4. Simulate Market Tick");
            System.out.println("5. View Portfolio & Performance");
            System.out.println("6. View Transaction History");
            System.out.println("7. Save Portfolio to File");
            System.out.println("8. Exit");
            System.out.print("Choose an option: ");

            if (!scanner.hasNextLine()) break;
            String choice = scanner.nextLine().trim();

            switch (choice) {
                case "1":
                    printMarketData(market);
                    break;
                case "2":
                    try {
                        System.out.print("Enter Stock Symbol (e.g., AAPL): ");
                        Stock stock = market.getStock(scanner.nextLine());
                        if (stock == null) {
                            System.out.println("Unknown symbol.");
                            break;
                        }
                        System.out.print("Enter quantity to buy: ");
                        int qty = Integer.parseInt(scanner.nextLine().trim());
                        Transaction tx = portfolio.buy(stock, qty);
                        portfolio.recordSnapshot(market);
                        System.out.println("Executed: " + tx);
                    } catch (Exception e) {
                        System.out.println("Trade rejected: " + e.getMessage());
                    }
                    break;
                case "3":
                    try {
                        System.out.print("Enter Stock Symbol: ");
                        Stock stock = market.getStock(scanner.nextLine());
                        if (stock == null) {
                            System.out.println("Unknown symbol.");
                            break;
                        }
                        System.out.print("Enter quantity to sell: ");
                        int qty = Integer.parseInt(scanner.nextLine().trim());
                        Transaction tx = portfolio.sell(stock, qty);
                        portfolio.recordSnapshot(market);
                        System.out.println("Executed: " + tx);
                    } catch (Exception e) {
                        System.out.println("Trade rejected: " + e.getMessage());
                    }
                    break;
                case "4":
                    market.tick();
                    portfolio.recordSnapshot(market);
                    printMarketData(market);
                    break;
                case "5":
                    printPortfolioSummary(user, market);
                    break;
                case "6":
                    System.out.println("\n=== TRANSACTION HISTORY ===");
                    if (portfolio.getTransactions().isEmpty()) {
                        System.out.println("No transactions yet.");
                    } else {
                        for (Transaction tx : portfolio.getTransactions()) {
                            System.out.println(tx);
                        }
                    }
                    break;
                case "7":
                    try {
                        portfolio.saveToFile(saveFile);
                        System.out.println("Portfolio saved to " + saveFile.getName());
                    } catch (IOException e) {
                        System.out.println("Failed to save: " + e.getMessage());
                    }
                    break;
                case "8":
                    running = false;
                    System.out.println("Trading session ended.");
                    break;
                default:
                    System.out.println("Invalid option.");
            }
        }
        scanner.close();
    }
}
