package pow;

import java.util.ArrayList;
import java.util.List;

/** Mines many test blocks at each difficulty and reports attempts and time. */
public final class DifficultyExperiment {

    public record Row(int difficulty, int runs, long expectedAttempts, long minAttempts,
                      long averageAttempts, long maxAttempts, double averageMilliseconds) { }

    private DifficultyExperiment() { }

    /** The input blocks are always the same, so attempts repeat exactly. Only the time changes. */
    public static List<Row> run(int fromDifficulty, int toDifficulty, int runs) {
        Miner miner = new Miner("Miner X");
        // Warm-up: Java runs new code slowly at first, which would make low difficulties look slow.
        for (int i = 0; i < 50; i++) {
            miner.mine(testBlock(1_000_000 + i, 3));
        }
        List<Row> rows = new ArrayList<>();
        for (int difficulty = fromDifficulty; difficulty <= toDifficulty; difficulty++) {
            long min = Long.MAX_VALUE;
            long max = 0;
            long total = 0;
            long time = 0;
            for (int run = 1; run <= runs; run++) {
                MiningResult result = miner.mine(testBlock(run, difficulty));
                min = Math.min(min, result.attempts());
                max = Math.max(max, result.attempts());
                total += result.attempts();
                time += result.nanoseconds();
            }
            rows.add(new Row(difficulty, runs, Math.round(Math.pow(16, difficulty)), min,
                    Math.round((double) total / runs), max, time / 1_000_000.0 / runs));
        }
        return rows;
    }

    private static Block testBlock(int run, int difficulty) {
        long time = Blockchain.GENESIS_TIME + run * 1000L;
        List<Transaction> transactions = List.of(
                Transaction.reward(1, "Miner X", time),
                new Transaction("TEST-" + run, "Customer A", "Customer B", 100, time));
        return Block.unmined(1, time, transactions, Blockchain.GENESIS.hash(), difficulty);
    }
}
