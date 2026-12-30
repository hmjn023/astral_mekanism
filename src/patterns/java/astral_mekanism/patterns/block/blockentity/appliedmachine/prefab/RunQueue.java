package astral_mekanism.patterns.block.blockentity.appliedmachine.prefab;

import java.util.ArrayDeque;
import java.util.function.ObjLongConsumer;

/** FIFO of logical requests. Only adjacent, completely equal states share storage. */
final class RunQueue<T> {
    private static final class Run<T> {
        final T value;
        long count;

        Run(T value, long count) {
            this.value = value;
            this.count = count;
        }
    }

    private final ArrayDeque<Run<T>> runs = new ArrayDeque<>();
    private long size;

    long size() {
        return size;
    }

    boolean isEmpty() {
        return runs.isEmpty();
    }

    void clear() {
        runs.clear();
        size = 0;
    }

    void addLast(T value) {
        addLast(value, 1);
    }

    void addLast(T value, long copies) {
        if (copies <= 0) {
            throw new IllegalArgumentException("Non-positive request count");
        }
        size = Math.addExact(size, copies);
        var tail = runs.peekLast();
        if (tail != null && tail.value.equals(value)) {
            tail.count += copies;
        } else {
            runs.addLast(new Run<>(value, copies));
        }
    }

    T removeFirst() {
        return take(1);
    }

    long firstCount() {
        return runs.getFirst().count;
    }

    T take(long copies) {
        var head = runs.getFirst();
        if (copies <= 0 || copies > head.count) {
            throw new IllegalArgumentException("Invalid run slice");
        }
        size -= copies;
        head.count -= copies;
        if (head.count == 0) {
            runs.removeFirst();
        }
        return head.value;
    }

    void forEachRun(ObjLongConsumer<T> visitor) {
        runs.forEach(run -> visitor.accept(run.value, run.count));
    }

    <R> R lookup(int slot, java.util.function.ToIntFunction<T> width,
                 java.util.function.BiFunction<T, Integer, R> read, R empty) {
        if (slot < 0) {
            return empty;
        }
        for (var run : runs) {
            int length = width.applyAsInt(run.value);
            if (length > 0 && slot / length < run.count) {
                return read.apply(run.value, slot % length);
            }
            slot -= (int) (length * run.count);
        }
        return empty;
    }

    boolean anyMatch(java.util.function.Predicate<T> predicate) {
        return runs.stream().anyMatch(run -> predicate.test(run.value));
    }
}
