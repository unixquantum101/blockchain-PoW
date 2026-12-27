package pow;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicBoolean;

/** Finds a nonce that gives a block hash with enough leading zeroes. */
public final class Miner {

    private final String name;

    public Miner(String name) {
        this.name = name;
    }

    public String name() {
        return name;
    }

    /** Mines until a valid nonce is found. */
    public MiningResult mine(Block candidate) {
        return mine(candidate, new AtomicBoolean(false)).orElseThrow();
    }

    /** Mines until a valid nonce is found, or until another thread sets 'stop' to true. */
    public Optional<MiningResult> mine(Block candidate, AtomicBoolean stop) {
        // Only the nonce changes, so the first part of the text is prepared once.
        byte[] fixedPart = candidate.hashTextWithoutNonce().getBytes(StandardCharsets.UTF_8);
        MessageDigest sha256 = HashUtil.newSha256();
        long start = System.nanoTime();

        for (long nonce = 0; !stop.get(); nonce++) {
            sha256.update(fixedPart);
            byte[] hash = sha256.digest(Long.toString(nonce).getBytes(StandardCharsets.UTF_8));
            if (HashUtil.hasLeadingZeroes(hash, candidate.difficulty())) {
                long time = System.nanoTime() - start;
                Block mined = candidate.withProof(nonce, HashUtil.toHex(hash));
                return Optional.of(new MiningResult(mined, nonce + 1, time));
            }
        }
        return Optional.empty();
    }
}
