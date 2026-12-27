package pow;

import java.util.List;
import java.util.Scanner;

/** Console menu. Run with a letter (a, b, c, d) or "all" to show scenarios without the menu. */
public final class Main {

    private static final int DEFAULT_DIFFICULTY = 4;

    private final Scanner input = new Scanner(System.in);
    private final List<Node> nodes = List.of(new Node("Node 1"), new Node("Node 2"), new Node("Node 3"));
    private int difficulty = DEFAULT_DIFFICULTY;
    private int nextPayment = 1;

    public static void main(String[] args) {
        if (args.length == 0) {
            new Main().menu();
            return;
        }
        switch (args[0].toLowerCase()) {
            case "a" -> Scenarios.scenarioA();
            case "b" -> Scenarios.scenarioB();
            case "c" -> Scenarios.scenarioC();
            case "d" -> Scenarios.scenarioD();
            case "all" -> Scenarios.runAll();
            default -> System.out.println("Use: a, b, c, d or all. Use no argument for the menu.");
        }
    }

    private void menu() {
        while (true) {
            Printer.title("PROOF OF WORK CLASSROOM SIMULATION  (difficulty " + difficulty + ")");
            System.out.println("""
                      1  Show nodes and balances      A  Scenario A: mine three blocks
                      2  Submit a payment             B  Scenario B: compare difficulty
                      3  Mine waiting payments        C  Scenario C: detect changed data
                      4  Set difficulty (2-5)         D  Scenario D: competing chains
                      5  Show the chain
                      6  Check chain integrity        0  Exit""".indent(2).stripTrailing());
            switch (ask("Choose").toUpperCase()) {
                case "1" -> Printer.nodes(nodes);
                case "2" -> submitPayment();
                case "3" -> mine();
                case "4" -> setDifficulty();
                case "5" -> Printer.chain(nodes.get(0).chain());
                case "6" -> nodes.forEach(n -> Printer.line(n.name() + " " + n.chain().validate()));
                case "A" -> Scenarios.scenarioA();
                case "B" -> Scenarios.scenarioB();
                case "C" -> Scenarios.scenarioC();
                case "D" -> Scenarios.scenarioD();
                case "0" -> {
                    return;
                }
                default -> Printer.line("Unknown choice.");
            }
        }
    }

    /** Reads one line. If the input ends, the program closes normally. */
    private String ask(String question) {
        System.out.print("\n" + question + ": ");
        return input.hasNextLine() ? input.nextLine().trim() : "0";
    }

    private void submitPayment() {
        String sender = ask("Sender (for example Customer A)");
        String receiver = ask("Receiver (for example Customer B)");
        long amount;
        try {
            amount = Long.parseLong(ask("Amount"));
        } catch (NumberFormatException e) {
            Printer.line("The amount must be a whole number.");
            return;
        }
        Transaction tx = new Transaction("PAY-" + nextPayment++, sender, receiver, amount,
                System.currentTimeMillis());
        nodes.forEach(node -> Printer.line(node.name() + " " + node.submit(tx)));
    }

    private void mine() {
        Miner miner = new Miner("Miner X");
        // A computer clock before the last block's time would make the block invalid.
        long time = Math.max(System.currentTimeMillis(), nodes.get(0).chain().latest().timestamp());
        MiningResult result = miner.mine(nodes.get(0).createCandidate(miner.name(), difficulty, time));
        Printer.mined(miner.name(), result);
        nodes.forEach(node -> Printer.line(node.name() + " " + node.receiveBlock(result.block())));
    }

    private void setDifficulty() {
        String answer = ask("New difficulty (2-5)");
        if (answer.matches("[2-5]")) {
            difficulty = Integer.parseInt(answer);
        } else {
            Printer.line("Please enter 2, 3, 4 or 5.");
        }
    }
}
