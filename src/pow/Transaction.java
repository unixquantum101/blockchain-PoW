package pow;

import java.util.regex.Pattern;

/** One payment of fictional units. A record is immutable: it cannot change after creation. */
public record Transaction(String id, String sender, String receiver, long amount, long timestamp) {

    /** Special sender used only for starting balances and mining rewards. */
    public static final String SYSTEM = "SYSTEM";
    public static final long MAX_AMOUNT = 1_000_000_000L;

    // The separators used in the hash format (comma, semicolon, pipe) are not allowed in names.
    // Without this rule, two different transactions could produce the same text to hash.
    private static final Pattern SAFE_TEXT = Pattern.compile("[A-Za-z0-9 _-]{1,40}");

    public static Transaction reward(int blockIndex, String miner, long timestamp) {
        return new Transaction("REWARD-" + blockIndex, SYSTEM, miner, Ledger.MINING_REWARD, timestamp);
    }

    public boolean isFromSystem() {
        return SYSTEM.equals(sender);
    }

    /** The exact text that represents this transaction when it is hashed. */
    public String toHashText() {
        return id + "," + sender + "," + receiver + "," + amount + "," + timestamp;
    }

    /** Checks the fields only. The balance is checked by the Ledger. */
    public Result checkFields() {
        if (!isSafe(id) || !isSafe(sender) || !isSafe(receiver)) {
            return Result.reject("transaction ID, sender and receiver are required and may only use "
                    + "letters, digits, spaces, '_' and '-'");
        }
        if (amount <= 0 || amount > MAX_AMOUNT) {
            return Result.reject("amount must be between 1 and " + MAX_AMOUNT);
        }
        if (timestamp <= 0) {
            return Result.reject("timestamp is required");
        }
        if (sender.equals(receiver)) {
            return Result.reject("sender and receiver must be different");
        }
        if (SYSTEM.equals(receiver)) {
            return Result.reject("SYSTEM cannot receive payments");
        }
        return Result.accept("fields are valid");
    }

    private static boolean isSafe(String text) {
        return text != null && !text.isBlank() && SAFE_TEXT.matcher(text).matches();
    }

    @Override
    public String toString() {
        return id + ": " + sender + " -> " + receiver + ", " + amount + " units";
    }
}
