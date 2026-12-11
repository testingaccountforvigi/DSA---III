import java.io.*;
import java.util.*;

/**
 * Case Study 115 - Corporate Hierarchy Path Totals (Heavy-Light Decomposition).
 *
 * Sums fixed employee scores on the reporting path between two employees.
 *   Build : O(n)        Query : O(log n)        Space : O(n)
 *
 * Input (whitespace separated, employees are numbered 1..n):
 *   n
 *   score_1 ... score_n
 *   n-1 lines : manager employee
 *   q
 *   q lines   : u v
 */
public class CorporateHierarchy {

    /** Largest accepted team size and score size; together they keep every sum inside a long. */
    static final int MAX_EMPLOYEES = 200_000;
    static final long MAX_SCORE = 1_000_000_000L;

    /** One contiguous block of the flattened array that belongs to the queried path. */
    static final class Range {
        final int from, to;       // positions in travel order (from > to means moving up)
        final long sum;

        Range(int from, int to, long sum) {
            this.from = from;
            this.to = to;
            this.sum = sum;
        }
    }

    /** Answer to one path query. */
    static final class PathResult {
        final int lca;            // lowest common manager of the two employees
        final long total;
        final List<Range> ranges; // listed in order from u to v

        PathResult(int lca, long total, List<Range> ranges) {
            this.lca = lca;
            this.total = total;
            this.ranges = ranges;
        }
    }

    /** The decomposed hierarchy. Arrays are 1-indexed; 0 means "none". */
    static final class HLD {
        final int n, root;
        final int[] parent, depth, size, heavy, head, pos, nodeAt;
        final long[] score, prefix;

        /**
         * @param score    score[i] is the score of employee i (index 0 unused)
         * @param children children.get(i) lists the direct reports of employee i
         * @param root     the only employee without a manager
         */
        HLD(long[] score, List<List<Integer>> children, int root) {
            this.n = score.length - 1;
            this.root = root;
            this.score = score;
            parent = new int[n + 1];
            depth = new int[n + 1];
            size = new int[n + 1];
            heavy = new int[n + 1];
            head = new int[n + 1];
            pos = new int[n + 1];
            nodeAt = new int[n + 1];
            prefix = new long[n + 1];

            int[] order = topDownOrder(children);
            findHeavyChildren(order);
            buildChains(children);
            buildPrefixSums();
        }

        /** Breadth-first order (managers before reports). No recursion, so deep trees are safe. */
        private int[] topDownOrder(List<List<Integer>> children) {
            int[] order = new int[n];
            order[0] = root;
            int tail = 1;
            for (int i = 0; i < tail; i++) {
                int u = order[i];
                for (int c : children.get(u)) {
                    parent[c] = u;
                    depth[c] = depth[u] + 1;
                    order[tail++] = c;
                }
            }
            if (tail != n) {
                throw new IllegalArgumentException(
                        "Hierarchy is not one tree: some employees cannot be reached from the root.");
            }
            return order;
        }

        /** Bottom-up pass: subtree sizes, then the child with the largest subtree is "heavy". */
        private void findHeavyChildren(int[] order) {
            for (int i = n - 1; i >= 0; i--) {
                int u = order[i];
                size[u] += 1;
                int p = parent[u];
                if (p != 0) {
                    size[p] += size[u];
                    if (heavy[p] == 0 || size[u] > size[heavy[p]]) {
                        heavy[p] = u;
                    }
                }
            }
        }

        /** Depth-first walk that visits the heavy child first, so each chain gets consecutive positions. */
        private void buildChains(List<List<Integer>> children) {
            Deque<Integer> stack = new ArrayDeque<>();
            stack.push(root);
            head[root] = root;
            int next = 1;
            while (!stack.isEmpty()) {
                int u = stack.pop();
                pos[u] = next;
                nodeAt[next] = u;
                next++;
                // Light children start new chains.
                for (int c : children.get(u)) {
                    if (c != heavy[u]) {
                        head[c] = c;
                        stack.push(c);
                    }
                }
                // Pushed last, so popped next: the chain continues without a gap.
                if (heavy[u] != 0) {
                    head[heavy[u]] = head[u];
                    stack.push(heavy[u]);
                }
            }
        }

        /** prefix[i] = sum of the scores at flattened positions 1..i. */
        private void buildPrefixSums() {
            for (int i = 1; i <= n; i++) {
                prefix[i] = prefix[i - 1] + score[nodeAt[i]];
            }
        }

        /** Sum of flattened positions l..r (inclusive). */
        long rangeSum(int l, int r) {
            return prefix[r] - prefix[l - 1];
        }

        /** Climbs chain by chain until u and v share a chain, adding one range per chain. */
        PathResult query(int u, int v) {
            List<Range> fromU = new ArrayList<>();   // climbing from u
            List<Range> fromV = new ArrayList<>();   // climbing from v
            long total = 0;

            while (head[u] != head[v]) {
                // Move the side whose chain head is deeper.
                if (depth[head[u]] >= depth[head[v]]) {
                    long s = rangeSum(pos[head[u]], pos[u]);
                    fromU.add(new Range(pos[u], pos[head[u]], s));
                    total += s;
                    u = parent[head[u]];
                } else {
                    long s = rangeSum(pos[head[v]], pos[v]);
                    fromV.add(new Range(pos[head[v]], pos[v], s));
                    total += s;
                    v = parent[head[v]];
                }
            }

            // Same chain: the shallower node is the lowest common manager.
            int lca = depth[u] <= depth[v] ? u : v;
            long s = rangeSum(Math.min(pos[u], pos[v]), Math.max(pos[u], pos[v]));
            total += s;
            fromU.add(new Range(pos[u], pos[v], s));

            Collections.reverse(fromV);   // v-side ranges were collected bottom-up
            fromU.addAll(fromV);
            return new PathResult(lca, total, fromU);
        }
    }

    // ------------------------------------------------------------------ input

    /** Reads whitespace-separated numbers and reports clear errors. */
    static final class Input {
        private final BufferedReader reader;
        private StringTokenizer tokens = new StringTokenizer("");

        Input(Reader source) {
            reader = new BufferedReader(source);
        }

        long next(String what, long min, long max) throws IOException {
            while (!tokens.hasMoreTokens()) {
                String line = reader.readLine();
                if (line == null) {
                    throw new IllegalArgumentException("Input ended while reading " + what + ".");
                }
                tokens = new StringTokenizer(line);
            }
            String token = tokens.nextToken();
            long value;
            try {
                value = Long.parseLong(token);
            } catch (NumberFormatException e) {
                throw new IllegalArgumentException("Expected a whole number for " + what + ", got '" + token + "'.");
            }
            if (value < min || value > max) {
                throw new IllegalArgumentException(
                        what + " must be between " + min + " and " + max + ", got " + value + ".");
            }
            return value;
        }
    }

    /** Reads the scores and reporting lines, validates them and builds the decomposition. */
    static HLD readHierarchy(Input in) throws IOException {
        System.err.println("Enter number of employees:");
        int n = (int) in.next("number of employees", 1, MAX_EMPLOYEES);

        System.err.println("Enter " + n + " scores:");
        long[] score = new long[n + 1];
        for (int i = 1; i <= n; i++) {
            score[i] = in.next("score of employee " + i, -MAX_SCORE, MAX_SCORE);
        }

        if (n > 1) {
            System.err.println("Enter " + (n - 1) + " reporting lines (manager employee):");
        }
        List<List<Integer>> children = new ArrayList<>(n + 1);
        for (int i = 0; i <= n; i++) {
            children.add(new ArrayList<>());
        }
        boolean[] hasManager = new boolean[n + 1];
        for (int i = 1; i < n; i++) {
            int manager = (int) in.next("manager id", 1, n);
            int employee = (int) in.next("employee id", 1, n);
            if (manager == employee) {
                throw new IllegalArgumentException("Employee " + employee + " cannot manage themselves.");
            }
            if (hasManager[employee]) {
                throw new IllegalArgumentException("Employee " + employee + " has two managers.");
            }
            hasManager[employee] = true;
            children.get(manager).add(employee);
        }

        // n-1 lines with distinct employees leave exactly one person without a manager.
        int root = 1;
        while (hasManager[root]) {
            root++;
        }
        return new HLD(score, children, root);
    }

    // ----------------------------------------------------------------- output

    static void printChains(HLD h, PrintWriter out) {
        out.println("=== HEAVY CHAINS ===");
        int chain = 1;
        int start = 1;
        for (int i = 1; i <= h.n; i++) {
            // A chain ends where the next position has a different head.
            if (i == h.n || h.head[h.nodeAt[i + 1]] != h.head[h.nodeAt[i]]) {
                StringBuilder members = new StringBuilder();
                for (int j = start; j <= i; j++) {
                    if (j > start) {
                        members.append(" -> ");
                    }
                    members.append(h.nodeAt[j]);
                }
                out.println("Chain " + chain++ + "  positions [" + start + ".." + i + "]  employees " + members);
                start = i + 1;
            }
        }

        out.println();
        out.println("=== FLATTENED ARRAY ===");
        out.println("pos  employee  score  prefix");
        for (int i = 1; i <= h.n; i++) {
            int u = h.nodeAt[i];
            out.printf("%3d  %8d  %5d  %6d%n", i, u, h.score[u], h.prefix[i]);
        }
    }

    static void printQuery(HLD h, int number, int u, int v, PrintWriter out) {
        PathResult result = h.query(u, v);
        out.println();
        out.println("Query " + number + ": " + u + " to " + v + "   (lowest common manager: " + result.lca + ")");
        for (Range r : result.ranges) {
            out.println("  range [" + Math.min(r.from, r.to) + ".." + Math.max(r.from, r.to) + "]"
                    + "  employees " + h.nodeAt[r.from] + " to " + h.nodeAt[r.to]
                    + "  sum = " + r.sum);
        }
        out.println("  PATH TOTAL = " + result.total);
    }

    public static void main(String[] args) {
        PrintWriter out = new PrintWriter(new BufferedWriter(new OutputStreamWriter(System.out)));
        try {
            Input in = new Input(new InputStreamReader(System.in));
            HLD hierarchy = readHierarchy(in);
            printChains(hierarchy, out);
            out.flush();

            System.err.println("Enter number of queries:");
            int q = (int) in.next("number of queries", 0, 200_000);
            out.println();
            out.println("=== PATH QUERIES ===");
            for (int i = 1; i <= q; i++) {
                System.err.println("Enter two employee ids:");
                int u = (int) in.next("employee id", 1, hierarchy.n);
                int v = (int) in.next("employee id", 1, hierarchy.n);
                printQuery(hierarchy, i, u, v, out);
                out.flush();
            }
        } catch (IllegalArgumentException | IOException e) {
            out.flush();
            System.err.println("Error: " + e.getMessage());
            System.exit(1);
        } finally {
            out.flush();
        }
    }
}


/*
 * DATA STRUCTURES USED
 * --------------------
 * Tree (general, rooted)   : the company hierarchy
 * Adjacency list           : List<List<Integer>> children (direct reports)
 * Queue (array based)      : int[] order, for BFS from the top manager
 * Stack                    : Deque<Integer> (ArrayDeque), for iterative DFS
 * Arrays                   : parent, depth, size, heavy, head, pos, nodeAt, score
 * Prefix sum array         : long[] prefix, sum of any range in O(1)
 * Dynamic list             : List<Range> (ArrayList), chain ranges of a query
 *
 * DATA TYPES USED
 * ---------------
 * int          : employee ids, positions, depth, subtree size
 * long         : scores, prefix sums, path totals (avoids int overflow)
 * boolean[]    : hasManager, to reject two managers and find the root
 * String       : input tokens and error messages
 *₹
 * USER-DEFINED CLASSES
 * --------------------
 * HLD          : builds the chains and answers queries
 * Range        : one array block used by a query (from, to, sum)
 * PathResult   : lowest common manager, total and list of ranges
 * Input        : reads and validates numbers
 *
 * JAVA UTILITY CLASSES
 * --------------------
 * BufferedReader, InputStreamReader, StringTokenizer : input
 * PrintWriter, BufferedWriter, OutputStreamWriter    : output
 * StringBuilder, Collections, Math                   : helpers
 *
 * ALGORITHM : Heavy-Light Decomposition with prefix sums
 * TIME      : build O(n), each query O(log n)
 * SPACE     : O(n)
 */