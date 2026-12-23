package com.linkup.catalog.igdb;

import java.time.Duration;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;
import org.springframework.web.client.RestClientException;

class IgdbRequestLimiter {

	private final Semaphore openRequests;

	private final Duration interval;

	private final Duration maxWait;

	private long nextStart = System.nanoTime();

	IgdbRequestLimiter(int maxOpenRequests, Duration interval, Duration maxWait) {
		this.openRequests = new Semaphore(maxOpenRequests, true);
		this.interval = interval;
		this.maxWait = maxWait;
	}

	<T> T execute(Supplier<T> request) {
		boolean acquired = false;
		try {
			acquired = openRequests.tryAcquire(maxWait.toMillis(), TimeUnit.MILLISECONDS);
			if (!acquired) {
				throw new RestClientException("Too many open IGDB requests");
			}
			TimeUnit.NANOSECONDS.sleep(reserveStart());
			return request.get();
		}
		catch (InterruptedException exception) {
			Thread.currentThread().interrupt();
			throw new RestClientException("Interrupted while waiting to call IGDB", exception);
		}
		finally {
			if (acquired) {
				openRequests.release();
			}
		}
	}

	private synchronized long reserveStart() {
		long now = System.nanoTime();
		long wait = Math.max(0, nextStart - now);
		nextStart = now + wait + interval.toNanos();
		return wait;
	}

}
