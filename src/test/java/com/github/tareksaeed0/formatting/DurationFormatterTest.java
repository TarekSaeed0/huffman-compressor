package com.github.tareksaeed0.formatting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class DurationFormatterTest {
	@ParameterizedTest
	@CsvSource({"0, 0ns", "999, 999ns", "1000, 1µs", "1500, 1µs 500ns",
			"1000000, 1ms", "2000000005, 2s 5ns", "61000000000, 1m 1s",
			"3600000000000, 1h", "90061000000000, 1d 1h",
			"3601999000000, 1h 1s"})
	void showsAtMostTheTwoLargestNonZeroUnits(long nanoSeconds,
			String expected) {
		assertEquals(expected, DurationFormatter.format(nanoSeconds));
	}

	@Test
	void negativeDurationsAreRejected() {
		assertThrows(IllegalArgumentException.class,
				() -> DurationFormatter.format(-1));
	}
}
