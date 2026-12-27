package pow;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.List;

/** An ordered list of blocks, plus the rules that decide if a chain is valid. */
public final class Blockchain {

    public static final int MIN_DIFFICULTY = 2;
    public static final int MAX_DIFFICULTY = 5;
    public static final String NO_PREVIOUS_HASH = "0".repeat(64);
    public static final long GENESIS_TIME = 1_796_083_200_000L; // 1 December 2026, 00:00 UTC

    /** Every node starts with exactly the same first block. It is agreed, not mined. */
    public static final Block GENESIS = createGenesis();

    private final List<Block> blocks = new ArrayList<>();
    private Ledger ledger = new Ledger();

    public Blockchain() {
        blocks.add(GENESIS);
        ledger.applyGenesis(GENESIS);
    }

    private static Block createGenesis() {
        List<Transaction> start = List.of(
                new Transaction("GENESIS-1", Transaction.SYSTEM, "Customer A", 1000, GENESIS_TIME),
                new Transaction("GENESIS-2", Transaction.SYSTEM, "Customer B", 500, GENESIS_TIME),
                new Transaction("GENESIS-3", Transaction.SYSTEM, "Merchant C", 200, GENESIS_TIME));
        Block block = Block.unmined(0, GENESIS_TIME, start, NO_PREVIOUS_HASH, 0);
        return block.withProof(0, block.calculateHash());
    }

    /** Adds a block only if it passes every check. The chain does not change on rejection. */
    public Result addBlock(Block block) {
        Ledger next = ledger.copy();
        Result result = checkBlock(latest(), block, next);
        if (result.ok()) {
            blocks.add(block);
            ledger = next;
        }
        return result;
    }

    /** Checks one block against the block before it, and applies it to the given ledger. */
    private static Result checkBlock(Block previous, Block block, Ledger ledgerCopy) {
        String name = "block " + block.index() + ": ";
        // 1. The content must match the stored hash.
        if (!block.calculateHash().equals(block.hash())) {
            return Result.reject(name + "content was changed, the recalculated hash does not match");
        }
        // 2. The block must be linked to the previous block.
        if (block.index() != previous.index() + 1) {
            return Result.reject(name + "wrong index, expected " + (previous.index() + 1));
        }
        if (!block.previousHash().equals(previous.hash())) {
            return Result.reject(name + "previous-hash link is broken");
        }
        if (block.timestamp() < previous.timestamp()) {
            return Result.reject(name + "timestamp is earlier than the previous block");
        }
        // 3. The proof of work must be real.
        if (block.difficulty() < MIN_DIFFICULTY || block.difficulty() > MAX_DIFFICULTY) {
            return Result.reject(name + "difficulty must be from " + MIN_DIFFICULTY
                    + " to " + MAX_DIFFICULTY);
        }
        if (!block.hash().startsWith("0".repeat(block.difficulty()))) {
            return Result.reject(name + "hash does not meet difficulty " + block.difficulty());
        }
        // 4. The payments must be valid.
        Result payments = ledgerCopy.applyBlock(block);
        if (!payments.ok()) {
            return Result.reject(name + payments.reason());
        }
        return Result.accept(name + "hash, link, proof of work and payments are valid");
    }

    /** Integrity check: starts at genesis and checks every block again. */
    public Result validate() {
        if (!blocks.get(0).hash().equals(GENESIS.hash())
                || !blocks.get(0).calculateHash().equals(GENESIS.hash())) {
            return Result.reject("block 0: genesis block is different");
        }
        Ledger replay = new Ledger();
        replay.applyGenesis(GENESIS);
        for (int i = 1; i < blocks.size(); i++) {
            Result result = checkBlock(blocks.get(i - 1), blocks.get(i), replay);
            if (!result.ok()) {
                return result;
            }
        }
        return Result.accept("all " + blocks.size() + " blocks are valid");
    }

    /**
     * Total expected number of hashes needed to build this chain.
     * One more leading hexadecimal zero needs 16 times more attempts, so work = 16^difficulty.
     */
    public BigInteger cumulativeWork() {
        BigInteger total = BigInteger.ZERO;
        for (Block block : blocks.subList(1, blocks.size())) {
            total = total.add(BigInteger.valueOf(16).pow(block.difficulty()));
        }
        return total;
    }

    public Blockchain copy() {
        Blockchain copy = new Blockchain();
        copy.blocks.clear();
        copy.blocks.addAll(blocks);
        copy.ledger = ledger.copy();
        return copy;
    }

    /** FOR THE ATTACK DEMO ONLY: replaces a block without any check. */
    public void overwriteBlockForDemo(Block block) {
        blocks.set(block.index(), block);
    }

    public Block latest() { return blocks.get(blocks.size() - 1); }
    public int height() { return latest().index(); }
    public Ledger ledger() { return ledger.copy(); }
    public List<Block> blocks() { return List.copyOf(blocks); }
}
