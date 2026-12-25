import java.util.concurrent.*;

class Monitor {
    public static void main(String[] args) throws Exception {
        var waiting = new CountDownLatch(1);
        var signal = new CountDownLatch(1);
        var lock = new Object();
        try (var executor = Executors.newVirtualThreadPerTaskExecutor()) {
            var first = executor.submit(() -> {
                synchronized (lock) {
                    waiting.countDown();
                    return signal.await(5, TimeUnit.SECONDS);
                }
            });
            waiting.await();
            // Only one carrier exists. It must be released for this task to run.
            executor.submit(signal::countDown);
            System.out.println(first.get());
        }
    }
}
