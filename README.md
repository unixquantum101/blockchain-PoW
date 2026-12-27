# Proof of Work (PoW) Blockchain Simulation

Final group assignment, Blockchain Technology, University of South-East Asia (USEA).
Group 2, Project 2: Mining and Chain Validation.

## Objective
A small Java program that shows how miners find a nonce, how nodes check the proof of work, how changed data is detected, and how nodes choose between two competing chains.

> This is a classroom model with fictional accounts and units. It is not production-ready, and it is not equivalent to Bitcoin, Ethereum or Hyperledger Fabric.

## Tools
- Java 21 (JDK). Java 17 or later should also work, but only Java 21 was tested.
- No other library or build tool is needed.

## Setup
1. Install a JDK and check it with `javac -version`.
2. Download or clone this repository, and open a terminal in its folder.

## Run
| Action | Linux or macOS | Windows |
|---|---|---|
| Open the menu | `./run.sh` | `run.bat` |
| Run one scenario (a, b, c or d) | `./run.sh a` | `run.bat a` |
| Run all scenarios | `./run.sh all` | `run.bat all` |
| Run all tests | `./test.sh` | `test.bat` |

The program was tested on Linux. Test the `.bat` files before a demonstration on Windows.

## Demonstration scenarios
| Scenario | What it shows |
|---|---|
| A | Three valid blocks are mined, checked by three nodes, and added. Invalid payments are rejected. |
| B | 20 blocks are mined at each difficulty from 2 to 5. Attempts and time are compared. |
| C | A payment in an old block is changed. The chain becomes invalid. Then the attacker mines the blocks again. |
| D | Two miners compete. Nodes choose the valid chain with the most cumulative work. |

Scenarios use fixed timestamps, so hashes, nonces and attempts repeat exactly. Mining time and the live race in Scenario D can change.

## Block hash format
```
index|timestamp|previousHash|difficulty|transactionsHash|nonce
```
- The text is UTF-8 and is hashed once with SHA-256.
- `transactionsHash` is the SHA-256 of all transactions joined with `;`.
- Each transaction is `id,sender,receiver,amount,timestamp`.
- Timestamps are milliseconds since 1 January 1970 (UTC).
- Difficulty is the number of zeroes (hexadecimal) at the start of the hash.

## Rules
- **Work of one block:** 16^difficulty, the expected number of attempts.
- **Chain selection:** use the valid chain with the most total work. If the work is equal, keep the first chain seen.
- **Mining reward:** 10 units, always the first transaction in a block.
- **Starting balances:** Customer A 1000, Customer B 500, Merchant C 200.

## Folders
| Path | Content |
|---|---|
| `src/pow` | Program source code |
| `test/pow` | 25 tests, with input, expected result and actual result |
| `evidence` | Saved output of the tests and scenarios |
| `diagrams` | Architecture, workflow, mining and chain-selection diagrams |

## Known limitations
- All nodes run in one program. There is no real network.
- Payments have no digital signatures, so the program cannot prove who sent a payment.
- The miner of a block chooses the difficulty (2 to 5). A real network sets it by a common rule.
- Data is kept in memory and is lost when the program closes.
- Transactions are hashed as one list, not as a Merkle tree.
