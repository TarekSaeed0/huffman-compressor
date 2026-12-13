package com.github.tareksaeed0.huffman.symbol;

import static com.github.tareksaeed0.TestSupport.bytes;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import java.util.Random;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SymbolPackerTest {
	@Test
	void packsTheFirstByteAsTheMostSignificant() {
		assertEquals(0x010203L, SymbolPacker.pack(bytes(1, 2, 3), 3));
	}

	@Test
	void bytesAreTreatedAsUnsigned() {
		assertEquals(0xFF80L, SymbolPacker.pack(bytes(0xFF, 0x80), 2));
		assertEquals(-1L, SymbolPacker.pack(
				bytes(255, 255, 255, 255, 255, 255, 255, 255), 8));
	}

	@Test
	void onlyTheRequestedNumberOfBytesIsPacked() {
		assertEquals(0x0102L, SymbolPacker.pack(bytes(1, 2, 3, 4), 2));
	}

	@Test
	void unpackKeepsLeadingZeros() {
		assertArrayEquals(bytes(0, 0, 7), SymbolPacker.unpack(7, 3));
	}

	@ParameterizedTest
	@ValueSource(ints = {1, 2, 3, 4, 5, 6, 7, 8})
	void unpackReversesPack(int symbolSize) {
		Random random = new Random(symbolSize);
		byte[] symbol = new byte[symbolSize];

		for (int i = 0; i < 500; i++) {
			random.nextBytes(symbol);

			assertArrayEquals(symbol, SymbolPacker
					.unpack(SymbolPacker.pack(symbol, symbolSize), symbolSize));
		}
	}
}
