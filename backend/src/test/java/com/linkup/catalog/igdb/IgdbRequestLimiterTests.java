package com.linkup.catalog.igdb;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClientException;

class IgdbRequestLimiterTests {

	@Test
	void spacesTheRequests() {
		Duration interval = Duration.ofMillis(100);
		IgdbRequestLimiter limiter = new IgdbRequestLimiter(8, interval, Duration.ofSeconds(1));
		List<Long> starts = new ArrayList<>();

		for (int request = 0; request < 4; request++) {
			limiter.execute(() -> starts.add(System.nanoTime()));
		}

		assertThat(starts.getLast() - starts.getFirst()).isGreaterThan(interval.multipliedBy(3).minusMillis(20).toNanos());
	}

	@Test
	void rejectsRequestsOverTheOpenLimitAndAcceptsThemAgainLater() throws InterruptedException {
		IgdbRequestLimiter limiter = new IgdbRequestLimiter(1, Duration.ZERO, Duration.ofMillis(50));
		CountDownLatch started = new CountDownLatch(1);
		CountDownLatch finish = new CountDownLatch(1);
		Thread openRequest = Thread.startVirtualThread(() -> limiter.execute(() -> {
			started.countDown();
			awaitLatch(finish);
			return null;
		}));
		started.await();

		assertThatExceptionOfType(RestClientException.class).isThrownBy(() -> limiter.execute(() -> "second"));

		finish.countDown();
		openRequest.join();
		assertThat(limiter.execute(() -> "third")).isEqualTo("third");
	}

	@Test
	void releasesTheRequestWhenItFails() {
		IgdbRequestLimiter limiter = new IgdbRequestLimiter(1, Duration.ZERO, Duration.ofMillis(50));

		assertThatExceptionOfType(RestClientException.class).isThrownBy(() -> limiter.execute(() -> {
			throw new RestClientException("timeout");
		})).withMessage("timeout");
		assertThat(limiter.execute(() -> "next")).isEqualTo("next");
	}

	private static void awaitLatch(CountDownLatch latch) {
		try {
			latch.await();
		}
		catch (InterruptedException exception) {
			Thread.currentThread().interrupt();
		}
	}

}
