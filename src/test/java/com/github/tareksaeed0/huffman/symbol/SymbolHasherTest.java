package com.github.tareksaeed0.huffman.symbol;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class SymbolHasherTest {
	@Test
	void equalSymbolsHaveEqualHashes() {
		assertEquals(SymbolHasher.hash(123456789L),
				SymbolHasher.hash(123456789L));
	}

	@Test
	void symbolsDifferingOnlyInHighBytesSpreadAcrossSlots() {
		Set<Integer> slots = new HashSet<>();

		for (long i = 0; i < 1024; i++) {
			slots.add(SymbolHasher.hash(i << 48) & 1023);
		}

		assertTrue(slots.size() > 500, "distinct slots " + slots.size());
	}
}
