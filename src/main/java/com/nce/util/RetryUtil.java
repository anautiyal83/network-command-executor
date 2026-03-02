package com.nce.util;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.concurrent.Callable;

/**
 * Simple retry utility with configurable attempts and delay.
 */
public class RetryUtil {

    private static final Logger log = LoggerFactory.getLogger(RetryUtil.class);

    /**
     * Execute a callable with retry logic.
     *
     * @param callable   the operation to execute
     * @param maxRetries maximum number of retries (0 = no retry, just execute once)
     * @param delayMs    delay between retries in milliseconds
     * @param <T>        return type
     * @return the result of the callable
     * @throws Exception if all attempts fail
     */
    public static <T> T executeWithRetry(Callable<T> callable, int maxRetries, long delayMs) throws Exception {
        Exception lastException = null;
        for (int attempt = 0; attempt <= maxRetries; attempt++) {
            try {
                return callable.call();
            } catch (Exception e) {
                lastException = e;
                if (attempt < maxRetries) {
                    log.warn("Attempt {} failed, retrying in {}ms: {}", attempt + 1, delayMs, e.getMessage());
                    Thread.sleep(delayMs);
                }
            }
        }
        throw lastException;
    }
}
