package dev.structureterminal.projection;

import java.util.ArrayDeque;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.BiFunction;
import java.util.function.LongSupplier;

/** One render-thread owner. Only prepare() sees a worker, and only with a frozen input. */
public final class PortalBakes<T, R> implements AutoCloseable {

    public interface Output<T, R> {

        void stage(T snapshot, R data, int section);

        void publish(T snapshot, int mask);

        void fail(RuntimeException error);
    }

    private final ThreadPoolExecutor workers;
    private final LongSupplier nanos;
    private final ArrayDeque<Lane> ready = new ArrayDeque<>();
    private boolean closed;

    public PortalBakes(int threads, int capacity, LongSupplier nanos) {
        if (threads < 1 || threads > 2) throw new IllegalArgumentException("portal worker count");
        this.nanos = nanos;
        workers = new ThreadPoolExecutor(
            threads,
            threads,
            15,
            TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(capacity),
            task -> {
                Thread t = new Thread(task, "HN Portal Mesh");
                t.setDaemon(true);
                t.setPriority(Thread.NORM_PRIORITY - 1);
                return t;
            });
        workers.allowCoreThreadTimeOut(true);
    }

    public Lane open(BiFunction<T, Integer, R> prepare, Output<T, R> sink) {
        if (closed) throw new IllegalStateException("closed portal queue");
        return new Lane(prepare, sink);
    }

    public final class Lane implements AutoCloseable {

        private final BiFunction<T, Integer, R> prepare;
        private final Output<T, R> sink;
        private T pending, current;
        private int waiting, batch, remaining;
        private FutureTask<R> job;
        private boolean disposed;

        private Lane(BiFunction<T, Integer, R> prepare, Output<T, R> sink) {
            this.prepare = prepare;
            this.sink = sink;
        }

        public void offer(T snapshot, int mask) {
            if (disposed || closed || mask == 0) return;
            if (job == null && waiting == 0) ready.addLast(this);
            pending = snapshot;
            waiting |= mask;
            start();
        }

        private void start() {
            if (job != null || waiting == 0) return;
            final T input = pending;
            final int mask = waiting;
            final BiFunction<T, Integer, R> build = prepare;
            FutureTask<R> task = new FutureTask<>(() -> build.apply(input, mask));
            try {
                workers.execute(task);
            } catch (RejectedExecutionException busy) {
                // Leave one coalesced snapshot here. Never run mesh work on the render thread.
                return;
            }
            current = input;
            batch = remaining = mask;
            job = task;
            pending = null;
            waiting = 0;
        }

        private boolean advance() {
            start();
            if (job == null || !job.isDone()) return false;
            try {
                int section = Integer.numberOfTrailingZeros(remaining);
                sink.stage(current, job.get(), section);
                remaining &= remaining - 1;
                if (remaining == 0) {
                    sink.publish(current, batch);
                    current = null;
                    job = null;
                    // Give other gates waiting on a saturated executor a turn first.
                }
            } catch (ExecutionException e) {
                failed(new IllegalStateException("Portal mesh preparation failed", e.getCause()));
            } catch (InterruptedException e) {
                Thread.currentThread()
                    .interrupt();
                failed(new IllegalStateException("Interrupted reading portal mesh", e));
            } catch (RuntimeException e) {
                failed(e);
            }
            return true;
        }

        private void failed(RuntimeException error) {
            close();
            sink.fail(error);
        }

        @Override
        public void close() {
            if (disposed) return;
            disposed = true;
            ready.remove(this);
            if (job != null) {
                job.cancel(true);
                workers.remove(job);
                job = null;
            }
            pending = current = null;
            waiting = batch = remaining = 0;
        }
    }

    /** One shared soft limit, including uploads for all visible gates. Rotate after every section. */
    public void pump(long budgetNanos) {
        if (budgetNanos <= 0 || ready.isEmpty()) return;
        long start = nanos.getAsLong();
        int attempts = ready.size();
        while (attempts > 0 && !ready.isEmpty() && nanos.getAsLong() - start < budgetNanos) {
            Lane lane = ready.removeFirst();
            boolean progress = lane.advance();
            if (!lane.disposed && (lane.job != null || lane.waiting != 0)) ready.addLast(lane);
            attempts = progress ? ready.size() : attempts - 1;
        }
    }

    @Override
    public void close() {
        closed = true;
        while (!ready.isEmpty()) ready.getFirst()
            .close();
        workers.shutdownNow();
    }
}
