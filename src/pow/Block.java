package pow;

import java.util.List;
import java.util.stream.Collectors;

/**
 * One block. Blocks are immutable, so mining creates a new Block object with the winning nonce.
 *
 * Exact text that is hashed (UTF-8, fields separated by '|'):
 *   index|timestamp|previousHash|difficulty|transactionsHash|nonce
 *
 * transactionsHash is the SHA-256 of all transactions joined with ';', where each transaction is:
 *   id,sender,receiver,amount,timestamp
 */
public final class Block {

    private final int index;
    private final long timestamp;
    private final List<Transaction> transactions;
    private final String previousHash;
    private final long nonce;
    private final int difficulty;
    private final String hash;

    public Block(int index, long timestamp, List<Transaction> transactions, String previousHash,
                 long nonce, int difficulty, String hash) {
        this.index = index;
        this.timestamp = timestamp;
        this.transactions = List.copyOf(transactions);
        this.previousHash = previousHash;
        this.nonce = nonce;
        this.difficulty = difficulty;
        this.hash = hash;
    }

    /** Creates a block that still needs to be mined: no nonce and no hash yet. */
    public static Block unmined(int index, long timestamp, List<Transaction> transactions,
                                String previousHash, int difficulty) {
        return new Block(index, timestamp, transactions, previousHash, 0, difficulty, "");
    }

    public Block withProof(long newNonce, String newHash) {
        return new Block(index, timestamp, transactions, previousHash, newNonce, difficulty, newHash);
    }

    /** FOR THE ATTACK DEMO ONLY: changes the transactions but keeps the old nonce and hash. */
    public Block tamperedCopy(List<Transaction> changedTransactions) {
        return new Block(index, timestamp, changedTransactions, previousHash, nonce, difficulty, hash);
    }

    public String transactionsHash() {
        return HashUtil.sha256(transactions.stream()
                .map(Transaction::toHashText).collect(Collectors.joining(";")));
    }

    /** Everything before the nonce. It stays the same while a miner tries different nonces. */
    public String hashTextWithoutNonce() {
        return index + "|" + timestamp + "|" + previousHash + "|" + difficulty + "|"
                + transactionsHash() + "|";
    }

    /** Recalculates the hash from the fields. It does not trust the stored hash. */
    public String calculateHash() {
        return HashUtil.sha256(hashTextWithoutNonce() + nonce);
    }

    public int index() { return index; }
    public long timestamp() { return timestamp; }
    public List<Transaction> transactions() { return transactions; }
    public String previousHash() { return previousHash; }
    public long nonce() { return nonce; }
    public int difficulty() { return difficulty; }
    public String hash() { return hash; }
}
