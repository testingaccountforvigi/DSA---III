import java.util.*;

/** Compares the HLD answers with a straightforward parent-walking sum on random trees. */
public class RandomCheck {

    static long naive(CorporateHierarchy.HLD h, int u, int v) {
        long total = 0;
        while (u != v) {
            if (h.depth[u] >= h.depth[v]) {
                total += h.score[u];
                u = h.parent[u];
            } else {
                total += h.score[v];
                v = h.parent[v];
            }
        }
        return total + h.score[u];
    }

    public static void main(String[] args) {
        Random random = new Random(115);
        int checked = 0;
        for (int test = 0; test < 3000; test++) {
            int n = 1 + random.nextInt(60);
            int[] label = new int[n];            // shuffled ids, so the root is not always 1
            for (int i = 0; i < n; i++) {
                label[i] = i + 1;
            }
            for (int i = n - 1; i > 0; i--) {
                int j = random.nextInt(i + 1);
                int t = label[i];
                label[i] = label[j];
                label[j] = t;
            }
            long[] score = new long[n + 1];
            List<List<Integer>> children = new ArrayList<>();
            for (int i = 0; i <= n; i++) {
                children.add(new ArrayList<>());
            }
            for (int i = 1; i <= n; i++) {
                score[i] = random.nextInt(2001) - 1000;
            }
            for (int i = 1; i < n; i++) {
                children.get(label[random.nextInt(i)]).add(label[i]);
            }
            CorporateHierarchy.HLD h = new CorporateHierarchy.HLD(score, children, label[0]);
            for (int q = 0; q < 50; q++) {
                int u = 1 + random.nextInt(n);
                int v = 1 + random.nextInt(n);
                long expected = naive(h, u, v);
                long actual = h.query(u, v).total;
                if (expected != actual) {
                    throw new AssertionError("Mismatch in test " + test + ": " + expected + " vs " + actual);
                }
                checked++;
            }
        }
        System.out.println("All " + checked + " random queries match the straightforward method.");
    }
}
