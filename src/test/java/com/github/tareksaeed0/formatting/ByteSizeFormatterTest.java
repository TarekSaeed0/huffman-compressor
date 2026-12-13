package com.github.tareksaeed0.formatting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import java.util.Locale;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class ByteSizeFormatterTest {
	private static Locale previous;

	@BeforeAll
	static void useAFixedLocale() {
		previous = Locale.getDefault();
		Locale.setDefault(Locale.US);
	}

	@AfterAll
	static void restoreTheLocale() {
		Locale.setDefault(previous);
	}

	@ParameterizedTest
	@CsvSource({"0, 0 B", "1023, 1023 B", "1024, 1.0 KB", "1536, 1.5 KB",
			"1048576, 1.0 MB", "1073741824, 1.0 GB", "1099511627776, 1.0 TB",
			"1125899906842624, 1.0 PB", "1152921504606846976, 1.0 EB",
			"9223372036854775807, 8.0 EB"})
	void formatsWithTheLargestFittingUnit(long byteSize, String expected) {
		assertEquals(expected, ByteSizeFormatter.format(byteSize));
	}

	@Test
	void negativeSizesAreRejected() {
		assertThrows(IllegalArgumentException.class,
				() -> ByteSizeFormatter.format(-1));
	}
}
