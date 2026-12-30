package astral_mekanism.patterns.block.blockentity.appliedmachine.prefab;

import java.util.ArrayDeque;
import java.util.Random;

public class RunQueueTest {
    public static void main(String[] args) {
        var q = new RunQueue<Integer>();
        for (int i = 0; i < 3_002_523; i++) q.addLast(4);
        assert q.firstCount() == 3_002_523;
        assert q.lookup(6_005_045, x -> 2, (x, i) -> i, -1) == 1;
        assert q.lookup(6_005_046, x -> 2, (x, i) -> i, -1) == -1;
        q.clear();
        var ref = new ArrayDeque<Integer>();
        var random = new Random(42);
        for (int tick = 0; tick < 5000; tick++) {
            int state = random.nextInt(1, 8);
            int copies = random.nextInt(1, 10);
            q.addLast(state, copies);
            for (int i = 0; i < copies; i++) ref.addLast(state);
            int budget = random.nextInt(60);
            int energy = random.nextInt(1, 9);
            int left = budget;
            for (int i = ref.size(); i > 0 && left > 0; i--) {
                int v = ref.removeFirst();
                if (v > energy) ref.addLast(v);
                else {
                    if (v > 1) ref.addLast(v - 1);
                    left--;
                }
            }
            for (long i = q.size(); i > 0 && budget > 0;) {
                long n = Math.min(i, q.firstCount());
                int v = q.removeFirst();
                if (v > energy) {
                    if (n > 1) q.take(n - 1);
                    q.addLast(v, n);
                    i -= n;
                } else {
                    if (v > 1) q.addLast(v - 1);
                    budget--;
                    i--;
                }
            }
            assert budget == left && q.size() == ref.size();
            var it = ref.iterator();
            q.forEachRun((v, n) -> {
                for (long i = 0; i < n; i++) assert v.equals(it.next());
            });
        }
        System.out.println("5000 ticks OK");
    }
}
