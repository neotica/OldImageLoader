package id.neotica.imageloader;

import android.view.View;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

final class RequestQueue {

    interface Processor {
        void process(ImageRequest request);
    }

    private static final AtomicInteger THREAD_COUNTER = new AtomicInteger();

    private final ExecutorService executor;
    private final Processor processor;
    private final Object lock = new Object();
    private final List<ImageRequest> pending = new ArrayList<ImageRequest>();

    RequestQueue(int threadPoolSize, Processor processor) {
        this.processor = processor;
        this.executor = Executors.newFixedThreadPool(threadPoolSize, new ThreadFactory() {
            @Override
            public Thread newThread(Runnable runnable) {
                Thread thread = new Thread(runnable, "OldImageLoader-" + THREAD_COUNTER.incrementAndGet());
                thread.setDaemon(true);
                return thread;
            }
        });
    }

    void submit(final ImageRequest request) {
        if (request == null) {
            return;
        }
        synchronized (lock) {
            pending.add(request);
        }
        executor.execute(new Runnable() {
            @Override
            public void run() {
                try {
                    processor.process(request);
                } finally {
                    synchronized (lock) {
                        pending.remove(request);
                    }
                }
            }
        });
    }

    void cancelForView(View view) {
        if (view == null) {
            return;
        }
        synchronized (lock) {
            for (int i = 0; i < pending.size(); i++) {
                ImageRequest request = pending.get(i);
                if (request.getView() == view) {
                    request.cancel();
                }
            }
        }
    }

    void cancelAll() {
        synchronized (lock) {
            for (int i = 0; i < pending.size(); i++) {
                pending.get(i).cancel();
            }
        }
    }
}
