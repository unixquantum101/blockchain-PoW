package pow;

/** A mined block, with the number of hashes tried and the time used. */
public record MiningResult(Block block, long attempts, long nanoseconds) {

    public double milliseconds() {
        return nanoseconds / 1_000_000.0;
    }
}
