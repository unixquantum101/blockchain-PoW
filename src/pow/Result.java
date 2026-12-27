package pow;

/** The outcome of a check: accepted or rejected, always with a reason. */
public record Result(boolean ok, String reason) {

    public static Result accept(String reason) {
        return new Result(true, reason);
    }

    public static Result reject(String reason) {
        return new Result(false, reason);
    }

    @Override
    public String toString() {
        return (ok ? "ACCEPTED: " : "REJECTED: ") + reason;
    }
}
