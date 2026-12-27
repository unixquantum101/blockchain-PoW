package pow;

import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/** Account balances and the IDs of all transactions that were already applied. */
public final class Ledger {

    public static final long MINING_REWARD = 10;

    private final Map<String, Long> balances = new TreeMap<>();
    private final Set<String> appliedIds = new HashSet<>();

    public Ledger copy() {
        Ledger copy = new Ledger();
        copy.balances.putAll(balances);
        copy.appliedIds.addAll(appliedIds);
        return copy;
    }

    public long balanceOf(String account) {
        return balances.getOrDefault(account, 0L);
    }

    public Map<String, Long> balances() {
        return Map.copyOf(balances);
    }

    /** Checks a normal customer payment against the current balances. */
    public Result checkPayment(Transaction tx) {
        Result fields = tx.checkFields();
        if (!fields.ok()) {
            return fields;
        }
        if (tx.isFromSystem()) {
            return Result.reject("only a mining reward may come from SYSTEM");
        }
        if (appliedIds.contains(tx.id())) {
            return Result.reject("transaction " + tx.id() + " was already applied");
        }
        if (balanceOf(tx.sender()) < tx.amount()) {
            return Result.reject("insufficient balance: " + tx.sender() + " has "
                    + balanceOf(tx.sender()) + " units but wants to send " + tx.amount());
        }
        return Result.accept("payment is valid");
    }

    /** Checks and applies one customer payment. */
    public Result applyPayment(Transaction tx) {
        Result check = checkPayment(tx);
        if (check.ok()) {
            move(tx);
        }
        return check;
    }

    /**
     * Applies all transactions of a mined block. The first must be the mining reward.
     * If this returns a rejection, the ledger may be partly changed, so call it on a copy.
     */
    public Result applyBlock(Block block) {
        if (block.transactions().isEmpty()) {
            return Result.reject("block has no mining reward");
        }
        Transaction reward = block.transactions().get(0);
        Result fields = reward.checkFields();
        if (!fields.ok()) {
            return fields;
        }
        if (!reward.isFromSystem() || reward.amount() != MINING_REWARD
                || !reward.id().equals("REWARD-" + block.index())) {
            return Result.reject("first transaction must be the mining reward of "
                    + MINING_REWARD + " units");
        }
        if (appliedIds.contains(reward.id())) {
            return Result.reject("transaction " + reward.id() + " was already applied");
        }
        move(reward);
        for (Transaction tx : block.transactions().subList(1, block.transactions().size())) {
            Result result = applyPayment(tx);
            if (!result.ok()) {
                return result;
            }
        }
        return Result.accept("all transactions are valid");
    }

    /** The genesis block creates the starting test balances. */
    void applyGenesis(Block genesis) {
        genesis.transactions().forEach(this::move);
    }

    private void move(Transaction tx) {
        if (!tx.isFromSystem()) {
            balances.merge(tx.sender(), -tx.amount(), Long::sum);
        }
        balances.merge(tx.receiver(), tx.amount(), Long::sum);
        appliedIds.add(tx.id());
    }
}
