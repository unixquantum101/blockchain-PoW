package pow;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * The four required demonstrations. They use fixed timestamps, so the hashes, nonces and
 * attempts are the same every time. Only the mining time and the live race can change.
 */
public final class Scenarios {

    private static final long T0 = Blockchain.GENESIS_TIME;
    private static final Miner MINER_X = new Miner("Miner X");
    private static final Miner MINER_Y = new Miner("Miner Y");

    private Scenarios() { }

    public static void runAll() {
        scenarioA();
        scenarioB();
        scenarioC();
        scenarioD();
    }

    private static Transaction pay(String id, String from, String to, long amount, int minute) {
        return new Transaction(id, from, to, amount, T0 + minute * 60_000L);
    }

    private static List<Node> threeNodes() {
        return List.of(new Node("Node 1"), new Node("Node 2"), new Node("Node 3"));
    }

    private static void submitToAll(List<Node> nodes, Transaction tx) {
        Result result = null;
        for (Node node : nodes) {
            result = node.submit(tx);
        }
        Printer.line(tx + "  =>  " + result);
    }

    /** One miner builds and mines the next block of a node, then sends it to all given nodes. */
    private static MiningResult mineAndSend(Miner miner, Node builder, List<Node> receivers,
                                            int difficulty, int minute) {
        Block candidate = builder.createCandidate(miner.name(), difficulty, T0 + minute * 60_000L);
        MiningResult result = miner.mine(candidate);
        Printer.mined(miner.name(), result);
        for (Node node : receivers) {
            Printer.line("  " + node.name() + " " + node.receiveBlock(result.block()));
        }
        return result;
    }

    public static void scenarioA() {
        Printer.title("SCENARIO A: Mine and add three valid blocks");
        List<Node> nodes = threeNodes();
        Printer.step("Starting balances (genesis block)");
        Printer.nodes(nodes);

        Printer.step("Block 1: one normal payment");
        submitToAll(nodes, pay("TX-1", "Customer A", "Customer B", 100, 1));
        mineAndSend(MINER_X, nodes.get(0), nodes, 3, 2);

        Printer.step("Block 2: a valid payment, and three payments that must be rejected");
        submitToAll(nodes, pay("TX-2", "Customer B", "Merchant C", 250, 3));
        submitToAll(nodes, pay("TX-1", "Customer A", "Customer B", 100, 1));
        submitToAll(nodes, pay("TX-3", "Merchant C", "Customer A", 9999, 3));
        submitToAll(nodes, pay("TX-4", "Customer A", "Customer B", -5, 3));
        mineAndSend(MINER_Y, nodes.get(1), nodes, 3, 4);

        Printer.step("Block 3: two payments in one block");
        submitToAll(nodes, pay("TX-5", "Customer A", "Merchant C", 75, 5));
        submitToAll(nodes, pay("TX-6", "Merchant C", "Customer B", 25, 5));
        mineAndSend(MINER_X, nodes.get(2), nodes, 3, 6);

        Printer.step("Final state: all nodes must be the same");
        Printer.nodes(nodes);
        Printer.line("Integrity check: " + nodes.get(0).chain().validate());
    }

    public static void scenarioB() {
        Printer.title("SCENARIO B: Increase the difficulty and compare");
        Printer.line("Each extra leading zero should need about 16 times more attempts.");
        Printer.line("Mining 20 blocks at each difficulty, please wait...");
        System.out.println();
        Printer.experiment(DifficultyExperiment.run(2, 5, 20));
        System.out.println();
        Printer.line("Expected = 16^difficulty. Attempts repeat in every run, the time does not.");
    }

    public static void scenarioC() {
        Printer.title("SCENARIO C: Change old data and detect it");
        Node node = new Node("Node 1");
        List<Node> one = List.of(node);
        Printer.step("Build an honest chain with three blocks");
        for (int i = 1; i <= 3; i++) {
            submitToAll(one, pay("TX-" + i, "Customer A", "Customer B", 100, i));
            mineAndSend(MINER_X, node, one, 3, i);
        }
        Printer.line("Integrity check: " + node.chain().validate());

        Printer.step("Attack 1: change TX-1 in block 1 (was 100 to Customer B, now 700 to Merchant C)");
        Blockchain attacked = node.chain().copy();
        Block original = attacked.blocks().get(1);
        List<Transaction> changed = new ArrayList<>(original.transactions());
        changed.set(1, pay("TX-1", "Customer A", "Merchant C", 700, 1));
        Block tampered = original.tamperedCopy(changed);
        attacked.overwriteBlockForDemo(tampered);
        Printer.line("Stored hash      : " + tampered.hash());
        Printer.line("Recalculated hash: " + tampered.calculateHash());
        Printer.line("Integrity check: " + attacked.validate());

        Printer.step("Attack 2: the attacker mines block 1 again");
        MiningResult redo = MINER_Y.mine(tampered);
        long attempts = redo.attempts();
        attacked.overwriteBlockForDemo(redo.block());
        Printer.line("New hash of block 1: " + redo.block().hash());
        Printer.line("Integrity check: " + attacked.validate());

        Printer.step("Attack 3: the attacker mines all later blocks again");
        for (int i = 2; i <= 3; i++) {
            Block old = attacked.blocks().get(i);
            Block relinked = Block.unmined(i, old.timestamp(), old.transactions(),
                    attacked.blocks().get(i - 1).hash(), old.difficulty());
            MiningResult next = MINER_Y.mine(relinked);
            attempts += next.attempts();
            attacked.overwriteBlockForDemo(next.block());
        }
        Printer.line(String.format("Total attempts used by the attacker: %,d", attempts));
        Printer.line("Integrity check: " + attacked.validate());
        Printer.line("The honest node receives the attacker's chain:");
        Printer.line("  " + node.name() + " " + node.receiveChain(attacked));
        Printer.line("Redoing the work makes the chain valid, but it must also have MORE work to win.");
    }

    public static void scenarioD() {
        Printer.title("SCENARIO D: Two miners compete, and nodes choose a chain");
        Printer.step("Part 1: live race between two threads (the winner can change in each run)");
        liveRace();

        Printer.step("Part 2: both miners find a valid block 1 at almost the same time");
        Node node1 = new Node("Node 1");
        Node node2 = new Node("Node 2");
        List<Node> both = List.of(node1, node2);
        submitToAll(both, pay("TX-1", "Customer A", "Customer B", 100, 1));
        mineAndSend(MINER_X, node1, List.of(node1), 3, 2);
        mineAndSend(MINER_Y, node2, List.of(node2), 3, 2);
        Printer.line("The nodes exchange chains. The work is equal, so each keeps the first one it saw:");
        exchange(node1, node2);
        Printer.line("Miner Y finds block 2 first, so its chain now has more work:");
        mineAndSend(MINER_Y, node2, List.of(node2), 3, 3);
        exchange(node1, node2);
        Printer.nodes(both);

        Printer.step("Part 3: a longer chain against a chain with more work");
        Node longer = new Node("Node 1");
        Node heavier = new Node("Node 2");
        Printer.line("The network is split. TX-7 reaches only Node 1.");
        submitToAll(List.of(longer), pay("TX-7", "Customer B", "Merchant C", 50, 4));
        for (int i = 1; i <= 3; i++) {
            mineAndSend(MINER_X, longer, List.of(longer), 3, 4 + i);
        }
        for (int i = 1; i <= 2; i++) {
            mineAndSend(MINER_Y, heavier, List.of(heavier), 4, 4 + i);
        }
        Printer.line(String.format("Node 1: 3 blocks x 16^3 = %,d work", longer.chain().cumulativeWork()));
        Printer.line(String.format("Node 2: 2 blocks x 16^4 = %,d work", heavier.chain().cumulativeWork()));
        Printer.line("The network is connected again:");
        exchange(longer, heavier);
        Printer.nodes(List.of(longer, heavier));
        Printer.line("TX-7 was in the losing chain. Waiting again on Node 1: " + longer.pending());
        Printer.line("A simple 'longest chain' rule would choose Node 1. We use the most work.");
    }

    private static void exchange(Node a, Node b) {
        Blockchain chainA = a.chain();
        Blockchain chainB = b.chain();
        Printer.line("  " + a.name() + " " + a.receiveChain(chainB));
        Printer.line("  " + b.name() + " " + b.receiveChain(chainA));
    }

    private static void liveRace() {
        Node node = new Node("Node 1");
        AtomicBoolean stop = new AtomicBoolean(false);
        List<CompletableFuture<Optional<MiningResult>>> miners = new ArrayList<>();
        for (Miner miner : List.of(MINER_X, MINER_Y)) {
            Block candidate = node.createCandidate(miner.name(), 5, System.currentTimeMillis());
            miners.add(CompletableFuture.supplyAsync(() -> {
                Optional<MiningResult> found = miner.mine(candidate, stop);
                // Only the first miner to finish may claim the win.
                return found.isPresent() && stop.compareAndSet(false, true) ? found : Optional.empty();
            }));
        }
        for (int i = 0; i < miners.size(); i++) {
            String name = i == 0 ? MINER_X.name() : MINER_Y.name();
            Optional<MiningResult> result = miners.get(i).join();
            if (result.isPresent()) {
                Printer.mined(name, result.get());
                Printer.line("  " + node.name() + " " + node.receiveBlock(result.get().block()));
            } else {
                Printer.line(name + " lost the race and stopped.");
            }
        }
    }
}
