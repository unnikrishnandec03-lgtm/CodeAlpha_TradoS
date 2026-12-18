/**
 * Represents a trader user account owning a trading portfolio.
 */
public class User {
    private final String userId;
    private final String fullName;
    private final Portfolio portfolio;

    public User(String userId, String fullName, double initialDeposit) {
        if (userId == null || userId.isBlank()) {
            throw new IllegalArgumentException("User ID cannot be blank.");
        }
        if (fullName == null || fullName.isBlank()) {
            throw new IllegalArgumentException("User name cannot be blank.");
        }
        this.userId = userId.trim();
        this.fullName = fullName.trim();
        this.portfolio = new Portfolio(this.fullName, initialDeposit);
    }

    public User(String userId, Portfolio portfolio) {
        if (userId == null || userId.isBlank()) {
            throw new IllegalArgumentException("User ID cannot be blank.");
        }
        if (portfolio == null) {
            throw new IllegalArgumentException("Portfolio cannot be null.");
        }
        this.userId = userId.trim();
        this.fullName = portfolio.getOwnerName();
        this.portfolio = portfolio;
    }

    public String getUserId() { return userId; }
    public String getFullName() { return fullName; }
    public Portfolio getPortfolio() { return portfolio; }
}
