# Corporate Hierarchy Path Totals

**DSA III · Case Study 115 · Heavy-Light Decomposition (Java)**

Finds the total of fixed employee scores on the reporting path between any two employees, and shows the chain ranges used.

## Run

Needs JDK 8 or newer. Run from the project folder.

```bash
javac -d out src/CorporateHierarchy.java
java -cp out CorporateHierarchy                              # type input yourself
java -cp out CorporateHierarchy < tests/test1_normal.txt     # or use a test file
```

## Input format

Employees are numbered `1..n`.

```
n                      number of employees
s1 s2 ... sn           score of each employee
manager employee       n-1 lines
q                      number of queries
u v                    q lines
```

## Example

For `tests/test1_normal.txt`, query `8 to 5` prints:

```
Query 2: 8 to 5   (lowest common manager: 2)
  range [6..6]  employees 8 to 8  sum = 9
  range [2..3]  employees 4 to 2  sum = 15
  range [7..7]  employees 5 to 5  sum = 5
  PATH TOTAL = 29
```

A range such as `[2..3]` means positions in the flattened array, not employee numbers.

## How it works

1. The child with the largest subtree is the **heavy** child; heavy edges form chains.
2. Employees are flattened so each chain is one continuous block.
3. Prefix sums give any block total in O(1).
4. A query jumps chain by chain and adds the blocks.

| Method | Build | Per query | Space |
|---|---|---|---|
| Walk up the managers | O(n) | O(n) | O(n) |
| HLD + prefix sums | O(n) | O(log n) | O(n) |

## Tests

| File | Case |
|---|---|
| `test1_normal.txt` | 10-employee hierarchy |
| `test2_single_employee.txt` | Boundary: one employee |
| `test3_straight_line.txt` | Boundary: single chain, totals larger than `int` |
| `test4_negative_star.txt` | Negative scores, many direct reports |
| `test5_invalid.txt` | Rejects an employee with two managers |

Compare against the straightforward method on random trees:

```bash
javac -d out src/CorporateHierarchy.java tests/RandomCheck.java
java -cp out RandomCheck
```

## Limits

- One tree: a single top manager, one manager for everyone else.
- `n` up to 200,000; up to 200,000 queries.
- Scores are whole numbers from -1,000,000,000 to 1,000,000,000.

## Files

```
src/CorporateHierarchy.java   program
tests/                        sample inputs and random check
Documentation.docx            design, pseudocode, dry run, test report, analysis
```
