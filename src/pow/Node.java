package pow;

import java.util.ArrayList;
import java.util.List;

/** One computer in the simulated network. It keeps its own chain and trusts nobody. */
public final class Node {

    private final String name;
    private Blockchain chain = new Blockchain();
    private final List<Transaction> pending = new ArrayList<>();

    public Node(String name) {
        this.name = name;
    }

    /** Checks a payment, including payments that are still waiting, and adds it to the waiting list. */
    public Result submit(Transaction tx) {
        Ledger expected = chain.ledger();
        pending.forEach(expected::applyPayment);
        Result result = expected.checkPayment(tx);
        if (result.ok()) {
            pending.add(tx);
        }
        return result;
    }

    /** Builds the next block: the miner's reward first, then all waiting payments. */
    public Block createCandidate(String minerName, int difficulty, long timestamp) {
        int index = chain.height() + 1;
        List<Transaction> transactions = new ArrayList<>();
        transactions.add(Transaction.reward(index, minerName, timestamp));
        transactions.addAll(pending);
        return Block.unmined(index, timestamp, transactions, chain.latest().hash(), difficulty);
    }

    /** Checks a block from the network and adds it if it is valid. */
    public Result receiveBlock(Block block) {
        Result result = chain.addBlock(block);
        if (result.ok()) {
            keepOnlyValid(List.copyOf(pending));
        }
        return result;
    }

    /**
     * Chain-selection rule: use the valid chain with the most cumulative work.
     * If the work is equal, keep the current chain (the one this node saw first).
     */
    public Result receiveChain(Blockchain other) {
        Result valid = other.validate();
        if (!valid.ok()) {
            return Result.reject("other chain is invalid, " + valid.reason());
        }
        if (other.cumulativeWork().compareTo(chain.cumulativeWork()) <= 0) {
            return Result.reject("work " + other.cumulativeWork() + " is not more than own work "
                    + chain.cumulativeWork() + ", keep own chain");
        }
        String reason = "work " + other.cumulativeWork() + " is more than own work "
                + chain.cumulativeWork() + ", switch chain";
        // Payments from the old chain go back to the waiting list if they are still valid.
        List<Transaction> toCheck = new ArrayList<>();
        for (Block block : chain.blocks().subList(1, chain.blocks().size())) {
            block.transactions().stream().filter(tx -> !tx.isFromSystem()).forEach(toCheck::add);
        }
        toCheck.addAll(pending);
        // Copy block by block, so the new ledger is rebuilt and not taken from the other node.
        Blockchain rebuilt = new Blockchain();
        other.blocks().stream().skip(1).forEach(rebuilt::addBlock);
        chain = rebuilt;
        keepOnlyValid(toCheck);
        return Result.accept(reason);
    }

    private void keepOnlyValid(List<Transaction> candidates) {
        pending.clear();
        candidates.forEach(this::submit); // submit() ignores used IDs and invalid payments
    }

    public String name() { return name; }
    public Blockchain chain() { return chain; }
    public List<Transaction> pending() { return List.copyOf(pending); }
}
