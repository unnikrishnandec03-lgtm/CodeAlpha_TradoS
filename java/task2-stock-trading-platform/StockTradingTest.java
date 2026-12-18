import java.io.File;
import java.io.IOException;

/**
 * Comprehensive verification suite for Stock Trading Platform.
 */
public class StockTradingTest {
    private static int passed = 0;
    private static int failed = 0;

    private static void assertEquals(double expected, double actual, double delta, String label) {
        if (Math.abs(expected - actual) <= delta) {
            passed++;
            System.out.println("[PASS] " + label + " (expected=" + expected + ", actual=" + actual + ")");
        } else {
            failed++;
            System.err.println("[FAIL] " + label + " (expected=" + expected + ", actual=" + actual + ")");
        }
    }

    private static void assertTrue(boolean condition, String label) {
        if (condition) {
            passed++;
            System.out.println("[PASS] " + label);
        } else {
            failed++;
            System.err.println("[FAIL] " + label);
        }
    }

    public static void main(String[] args) throws IOException {
        System.out.println("Running StockTradingTest...");
        Market market = new Market(101L);
        User user = new User("USR-01", "Test Trader", 5000.00);
        Portfolio portfolio = user.getPortfolio();

        // Test 1: User & initial Market state
        assertTrue(user.getUserId().equals("USR-01") && user.getFullName().equals("Test Trader"),
                "User OOP entity stores ID and name");
        assertTrue(market.getAllStocks().size() >= 6, "Market initialized with stock quotes");

        // Test 2: Buy operation & cash deduction
        Stock aapl = market.getStock("AAPL");
        aapl.updatePrice(200.00);
        Transaction buyTx = portfolio.buy(aapl, 10);
        assertEquals(3000.00, portfolio.getCashBalance(), 0.01, "Cash reduced after buying 10 AAPL @ $200");
        assertTrue(portfolio.getShares("AAPL") == 10, "Holdings updated to 10 AAPL");
        assertTrue(buyTx.getType() == Transaction.Type.BUY, "Transaction recorded as BUY");

        // Test 3: Insufficient funds guard
        boolean blockedInsufficientFunds = false;
        try {
            portfolio.buy(aapl, 100);
        } catch (IllegalStateException e) {
            blockedInsufficientFunds = true;
        }
        assertTrue(blockedInsufficientFunds, "Insufficient funds trade rejected");

        // Test 4: Price appreciation & portfolio performance over time
        aapl.updatePrice(250.00);
        portfolio.recordSnapshot(market);
        assertEquals(5500.00, portfolio.getTotalPortfolioValue(market), 0.01, "Total equity reflects AAPL gain");
        assertEquals(10.0, portfolio.getTotalReturnPercent(market), 0.01, "Portfolio return is +10.0%");
        assertTrue(portfolio.getValueHistory().size() == 2, "Value timeline tracks performance snapshots");

        // Test 5: Sell operation & oversell guard
        portfolio.sell(aapl, 4);
        assertTrue(portfolio.getShares("AAPL") == 6, "Shares reduced to 6 after selling 4");
        assertEquals(4000.00, portfolio.getCashBalance(), 0.01, "Cash increased after selling 4 AAPL @ $250");

        boolean blockedOversell = false;
        try {
            portfolio.sell(aapl, 10);
        } catch (IllegalStateException e) {
            blockedOversell = true;
        }
        assertTrue(blockedOversell, "Selling more shares than owned rejected");

        // Test 6: Market tick simulation updates stock price history
        market.tick();
        assertTrue(aapl.getPriceHistory().size() >= 3, "Market tick appends price history");

        // Test 7: File I/O save and reload
        File tempFile = File.createTempFile("portfolio_test_", ".txt");
        tempFile.deleteOnExit();
        portfolio.saveToFile(tempFile);
        Portfolio reloaded = Portfolio.loadFromFile(tempFile);
        assertEquals(portfolio.getCashBalance(), reloaded.getCashBalance(), 0.01, "File I/O preserves cash balance");
        assertTrue(reloaded.getShares("AAPL") == 6, "File I/O preserves holdings");
        assertTrue(reloaded.getTransactions().size() == 2, "File I/O preserves transaction ledger");
        assertTrue(reloaded.getValueHistory().size() == 2, "File I/O preserves performance history");

        System.out.println("\nSummary: " + passed + " passed, " + failed + " failed.");
        if (failed > 0) {
            System.exit(1);
        }
    }
}
