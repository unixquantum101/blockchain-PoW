package pow;

import java.util.List;
import java.util.TreeMap;

/** All console output that is shared by the menu and the demo scenarios. */
public final class Printer {

    private Printer() { }

    public static void title(String text) {
        System.out.println("\n" + "=".repeat(78) + "\n" + text + "\n" + "=".repeat(78));
    }

    public static void step(String text) {
        System.out.println("\n--- " + text);
    }

    public static void line(String text) {
        System.out.println("  " + text);
    }

    public static void mined(String miner, MiningResult result) {
        Block b = result.block();
        System.out.printf("  %s mined block %d%n", miner, b.index());
        System.out.printf("    difficulty : %d%n    nonce      : %d%n", b.difficulty(), b.nonce());
        System.out.printf("    attempts   : %,d%n    time       : %.2f ms%n",
                result.attempts(), result.milliseconds());
        System.out.printf("    previous   : %s%n    hash       : %s%n", b.previousHash(), b.hash());
    }

    public static void chain(Blockchain chain) {
        for (Block b : chain.blocks()) {
            System.out.printf("  Block %d | difficulty %d | nonce %d%n", b.index(), b.difficulty(), b.nonce());
            System.out.println("    previous: " + b.previousHash());
            System.out.println("    hash    : " + b.hash());
            b.transactions().forEach(tx -> System.out.println("    " + tx));
        }
    }

    public static void nodes(List<Node> nodes) {
        for (Node node : nodes) {
            System.out.printf("  %s | height %d | work %,d | latest hash %s...%n", node.name(),
                    node.chain().height(), node.chain().cumulativeWork(), shortHash(node.chain().latest()));
            System.out.println("    balances: " + new TreeMap<>(node.chain().ledger().balances()));
        }
    }

    public static String shortHash(Block block) {
        return block.hash().substring(0, 12);
    }

    public static void experiment(List<DifficultyExperiment.Row> rows) {
        System.out.printf("  %-10s %5s %12s %10s %12s %12s %12s%n", "Difficulty", "Runs", "Expected",
                "Min", "Average", "Max", "Avg time ms");
        for (DifficultyExperiment.Row r : rows) {
            System.out.printf("  %-10d %5d %,12d %,10d %,12d %,12d %12.2f%n", r.difficulty(), r.runs(),
                    r.expectedAttempts(), r.minAttempts(), r.averageAttempts(), r.maxAttempts(),
                    r.averageMilliseconds());
        }
    }
}
