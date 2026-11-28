package org.schimodie.common.utils;

import java.util.concurrent.Callable;

public record ExponentialBackoffRetryable<O>(int maxRetries, int baseTimeInMillis) implements Retryable<O> {
    @Override
    public O retry(Callable<O> callable) throws RetryableException {
        Throwable caughtThrowable = null;

        for (int retries = 0; retries < maxRetries; ++retries) {
            try {
                Thread.sleep(((1L << retries) - 1) * baseTimeInMillis);
                return callable.call();
            } catch (Throwable t) {
                caughtThrowable = t;
            }
        }

        String message = "Reached the maximum number of retries (%s)".formatted(maxRetries);
        throw caughtThrowable == null
                ? new RetryableException(message)
                : new RetryableException(message, caughtThrowable);
    }
}
