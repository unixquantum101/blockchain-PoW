package pow;

import java.util.ArrayList;
import java.util.List;

/**
 * Simple tests that need no external library. Each test prints its input, expected result and
 * actual result, so the output can be used as test evidence. Exit code 1 means a test failed.
 */
public final class AllTests {

    private static final long T0 = Blockchain.GENESIS_TIME;
    private static final Miner MINER = new Miner("Miner X");
    private static int passed;
    private static int failed;

    public static void main(String[] args) {
        hashing();
        mining();
        payments();
        blockChecks();
        tampering();
        chainSelection();
        difficulty();
        currentTime();
        System.out.printf("%nRESULT: %d passed, %d failed%n", passed, failed);
        if (failed > 0) {
            System.exit(1);
        }
    }

    private static void check(String id, String name, String input, Object expected, Object actual) {
        boolean ok = expected.equals(actual);
        if (ok) {
            passed++;
        } else {
            failed++;
        }
        System.out.printf("%n%s  %s  [%s]%n  Input   : %s%n  Expected: %s%n  Actual  : %s%n",
                id, name, ok ? "PASS" : "FAIL", input, expected, actual);
    }

    private static Transaction pay(String id, String from, String to, long amount) {
        return new Transaction(id, from, to, amount, T0 + 1000);
    }

    /** Mines one block with the given payments on top of a chain. It does not add the block. */
    private static Block mineOn(Blockchain chain, int difficulty, Transaction... payments) {
        int index = chain.height() + 1;
        long time = chain.latest().timestamp() + 60_000;
        List<Transaction> all = new ArrayList<>();
        all.add(Transaction.reward(index, MINER.name(), time));
        all.addAll(List.of(payments));
        return MINER.mine(Block.unmined(index, time, all, chain.latest().hash(), difficulty)).block();
    }

    private static Blockchain chainOf(int blocks, int difficulty) {
        Blockchain chain = new Blockchain();
        for (int i = 1; i <= blocks; i++) {
            chain.addBlock(mineOn(chain, difficulty, pay("TX-" + i, "Customer A", "Customer B", 100)));
        }
        return chain;
    }

    private static void hashing() {
        // Published SHA-256 example value for the text "abc".
        check("T01", "SHA-256 gives the published result", "abc",
                "ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", HashUtil.sha256("abc"));
        Block block = mineOn(new Blockchain(), 2);
        // Builds the documented text by hand, so an accidental change of the format is found.
        Transaction reward = block.transactions().get(0);
        String transactionsHash = HashUtil.sha256("REWARD-1,SYSTEM,Miner X,10," + reward.timestamp());
        String text = "1|" + block.timestamp() + "|" + Blockchain.GENESIS.hash() + "|2|"
                + transactionsHash + "|" + block.nonce();
        check("T02", "Block hash follows the documented format",
                "index|timestamp|previousHash|difficulty|transactionsHash|nonce",
                HashUtil.sha256(text), block.hash());
    }

    private static void mining() {
        Block block = mineOn(new Blockchain(), 4);
        check("T03", "Mined hash meets difficulty 4", "first 4 characters of the hash",
                "0000", block.hash().substring(0, 4));
        Blockchain chain = chainOf(3, 2);
        check("T04", "Three blocks are mined and linked", "genesis plus 3 mined blocks",
                "ACCEPTED: all 4 blocks are valid", chain.validate().toString());
    }

    private static void payments() {
        Node node = new Node("Node 1");
        check("T05", "Valid payment", "Customer A (1000) sends 100", true,
                node.submit(pay("TX-1", "Customer A", "Customer B", 100)).ok());
        check("T06", "Insufficient balance", "Merchant C (200) sends 201",
                "REJECTED: insufficient balance: Merchant C has 200 units but wants to send 201",
                node.submit(pay("TX-2", "Merchant C", "Customer A", 201)).toString());
        check("T07", "Same payment while the first is waiting", "submit TX-1 again",
                "REJECTED: transaction TX-1 was already applied",
                node.submit(pay("TX-1", "Customer A", "Customer B", 100)).toString());
        check("T08", "Waiting payments count against the balance", "Customer A sends 901 more", false,
                node.submit(pay("TX-3", "Customer A", "Customer B", 901)).ok());
        check("T09", "Zero amount", "amount 0", false,
                node.submit(pay("TX-4", "Customer A", "Customer B", 0)).ok());
        check("T10", "Empty receiver", "receiver is empty", false,
                node.submit(pay("TX-5", "Customer A", "", 10)).ok());
        check("T11", "User pretends to be SYSTEM", "SYSTEM sends 10 to Customer A", false,
                node.submit(pay("TX-6", Transaction.SYSTEM, "Customer A", 10)).ok());

        Blockchain chain = chainOf(1, 2);
        check("T12", "Replay of a payment in a later block", "TX-1 again in block 2",
                "REJECTED: block 2: transaction TX-1 was already applied",
                chain.addBlock(mineOn(chain, 2, pay("TX-1", "Customer A", "Customer B", 100))).toString());
        check("T13", "Rejected block does not change the ledger", "balance of Customer A after T12",
                900L, chain.ledger().balanceOf("Customer A"));
    }

    private static void blockChecks() {
        Blockchain chain = new Blockchain();
        Block good = mineOn(chain, 2);
        Block noProof = Block.unmined(1, good.timestamp(), good.transactions(), good.previousHash(), 5);
        noProof = noProof.withProof(0, noProof.calculateHash());
        check("T14", "Block without real proof of work", "correct hash, but not mined",
                "REJECTED: block 1: hash does not meet difficulty 5", chain.addBlock(noProof).toString());

        Block wrongLink = MINER.mine(Block.unmined(1, good.timestamp(), good.transactions(),
                "f".repeat(64), 2)).block();
        check("T15", "Wrong previous hash", "previous hash is ffff...",
                "REJECTED: block 1: previous-hash link is broken", chain.addBlock(wrongLink).toString());

        Transaction greedy = new Transaction("REWARD-1", Transaction.SYSTEM, "Miner X", 9999, T0 + 1000);
        Block badReward = MINER.mine(Block.unmined(1, good.timestamp(), List.of(greedy),
                good.previousHash(), 2)).block();
        check("T16", "Miner takes too much reward", "reward of 9999 units", false,
                chain.addBlock(badReward).ok());
    }

    private static void currentTime() {
        Blockchain chain = new Blockchain();
        long now = System.currentTimeMillis();
        Block block = MINER.mine(Block.unmined(1, now, List.of(Transaction.reward(1, "Miner X", now)),
                chain.latest().hash(), 2)).block();
        check("T25", "Block with the real computer time is accepted", "timestamp = now", true,
                chain.addBlock(block).ok());
    }

    private static void tampering() {
        Blockchain chain = chainOf(3, 2);
        Block original = chain.blocks().get(1);
        List<Transaction> changed = new ArrayList<>(original.transactions());
        changed.set(1, pay("TX-1", "Customer A", "Merchant C", 700));
        Block tampered = original.tamperedCopy(changed);

        Blockchain attacked = chain.copy();
        attacked.overwriteBlockForDemo(tampered);
        check("T17", "Changed payment in an old block", "TX-1 in block 1 changed from 100 to 700",
                "REJECTED: block 1: content was changed, the recalculated hash does not match",
                attacked.validate().toString());

        attacked.overwriteBlockForDemo(MINER.mine(tampered).block());
        check("T18", "Changed block is mined again", "only block 1 is mined again",
                "REJECTED: block 2: previous-hash link is broken", attacked.validate().toString());
    }

    private static void chainSelection() {
        Blockchain longer = chainOf(3, 2);   // work 3 x 256 = 768
        Blockchain heavier = chainOf(1, 3);  // work 1 x 4096 = 4096
        Node node = new Node("Node 1");
        longer.blocks().stream().skip(1).forEach(node::receiveBlock);
        check("T19", "Shorter chain with more work wins", "own work 768, other work 4096",
                "ACCEPTED: work 4096 is more than own work 768, switch chain",
                node.receiveChain(heavier).toString());
        check("T20", "Payments of the losing chain wait again", "TX-1 is in both chains, TX-2 and TX-3 are not",
                List.of("TX-2", "TX-3"), node.pending().stream().map(Transaction::id).toList());
        check("T21", "Equal work keeps the first chain", "same chain is received again", false,
                node.receiveChain(heavier).ok());

        Blockchain invalid = chainOf(3, 3);
        Block block = invalid.blocks().get(2);
        invalid.overwriteBlockForDemo(block.tamperedCopy(block.transactions().subList(0, 1)));
        check("T22", "Invalid chain loses, even with more work", "3 blocks of difficulty 3, block 2 changed",
                false, node.receiveChain(invalid).ok());
    }

    private static void difficulty() {
        List<DifficultyExperiment.Row> first = DifficultyExperiment.run(2, 4, 10);
        List<DifficultyExperiment.Row> second = DifficultyExperiment.run(2, 4, 10);
        check("T23", "Average attempts increase with difficulty", "difficulty 2, 3 and 4, 10 runs each", true,
                first.get(0).averageAttempts() < first.get(1).averageAttempts()
                        && first.get(1).averageAttempts() < first.get(2).averageAttempts());
        check("T24", "Experiment is repeatable", "run it twice and compare average attempts",
                first.stream().map(DifficultyExperiment.Row::averageAttempts).toList(),
                second.stream().map(DifficultyExperiment.Row::averageAttempts).toList());
    }
}
