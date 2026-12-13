package com.github.tareksaeed0.huffman.frequency;

import static com.github.tareksaeed0.TestSupport.bytes;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import com.github.tareksaeed0.data.ByteArray;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SymbolFrequencyTableTest {
	private static Map<ByteArray, Long> contents(SymbolFrequencyTable table) {
		Map<ByteArray, Long> result = new HashMap<>();
		table.forEach((symbol, frequency) -> assertNull(
				result.put(new ByteArray(symbol.clone()), frequency)));
		return result;
	}

	@ParameterizedTest
	@ValueSource(ints = {0, -1})
	void factoryRejectsNonPositiveSizes(int symbolSize) {
		assertThrows(IllegalArgumentException.class,
				() -> SymbolFrequencyTableFactory.create(symbolSize));
	}

	@Test
	void factoryPicksTheImplementationBySymbolSize() {
		assertInstanceOf(DirectArraySymbolFrequencyTable.class,
				SymbolFrequencyTableFactory.create(1));
		assertInstanceOf(DirectArraySymbolFrequencyTable.class,
				SymbolFrequencyTableFactory.create(2));
		assertInstanceOf(PrimitiveHashMapSymbolFrequencyTable.class,
				SymbolFrequencyTableFactory.create(3));
		assertInstanceOf(PrimitiveHashMapSymbolFrequencyTable.class,
				SymbolFrequencyTableFactory.create(8));
		assertInstanceOf(ObjectHashMapSymbolFrequencyTable.class,
				SymbolFrequencyTableFactory.create(9));
	}

	@Test
	void implementationsRejectUnsupportedSizes() {
		assertThrows(IllegalArgumentException.class,
				() -> new DirectArraySymbolFrequencyTable(0));
		assertThrows(IllegalArgumentException.class,
				() -> new DirectArraySymbolFrequencyTable(3));
		assertThrows(IllegalArgumentException.class,
				() -> new PrimitiveHashMapSymbolFrequencyTable(0));
		assertThrows(IllegalArgumentException.class,
				() -> new PrimitiveHashMapSymbolFrequencyTable(9));
	}

	@ParameterizedTest
	@ValueSource(ints = {1, 2, 3, 8, 9})
	void newTableIsEmpty(int symbolSize) {
		SymbolFrequencyTable table =
				SymbolFrequencyTableFactory.create(symbolSize);

		assertEquals(0, table.size());
		assertEquals(Map.of(), contents(table));
	}

	@ParameterizedTest
	@ValueSource(ints = {1, 2, 3, 8, 9})
	void allZeroSymbolIsCounted(int symbolSize) {
		SymbolFrequencyTable table =
				SymbolFrequencyTableFactory.create(symbolSize);

		table.add(new byte[symbolSize]);
		table.add(new byte[symbolSize]);

		assertEquals(1, table.size());
		assertEquals(Map.of(new ByteArray(new byte[symbolSize]), 2L),
				contents(table));
	}

	@ParameterizedTest
	@ValueSource(ints = {1, 2, 3, 8, 9})
	void callerMayReuseTheSymbolBuffer(int symbolSize) {
		SymbolFrequencyTable table =
				SymbolFrequencyTableFactory.create(symbolSize);
		byte[] buffer = new byte[symbolSize];

		buffer[0] = 1;
		table.add(buffer);
		buffer[0] = 2;
		table.add(buffer);

		assertEquals(2, table.size());
		assertEquals(2, contents(table).size());
	}

	@ParameterizedTest
	@ValueSource(ints = {2, 3, 4, 8, 9})
	void countsMatchAReferenceMapWithManyDistinctSymbols(int symbolSize) {
		SymbolFrequencyTable table =
				SymbolFrequencyTableFactory.create(symbolSize);
		Map<ByteArray, Long> expected = new HashMap<>();
		Random random = new Random(symbolSize);

		for (int i = 0; i < 20_000; i++) {
			byte[] symbol = new byte[symbolSize];
			symbol[0] = (byte) random.nextInt(32);
			symbol[symbolSize - 1] = (byte) random.nextInt(256);
			table.add(symbol);
			expected.merge(new ByteArray(symbol), 1L, Long::sum);
		}

		assertEquals(expected.size(), table.size());
		assertEquals(expected, contents(table));
	}

	@Test
	void primitiveTableKeepsSymbolsThatShareAllButOneByte() {
		SymbolFrequencyTable table = new PrimitiveHashMapSymbolFrequencyTable(8);

		table.add(bytes(1, 0, 0, 0, 0, 0, 0, 0));
		table.add(bytes(0, 0, 0, 0, 0, 0, 0, 1));

		assertEquals(2, table.size());
	}

	@ParameterizedTest
	@ValueSource(ints = {2, 3, 9})
	void theSameBytesInADifferentOrderAreDistinctSymbols(int symbolSize) {
		SymbolFrequencyTable table =
				SymbolFrequencyTableFactory.create(symbolSize);
		byte[] first = new byte[symbolSize];
		byte[] second = new byte[symbolSize];
		first[0] = 1;
		second[symbolSize - 1] = 1;

		table.add(first);
		table.add(second);

		assertEquals(2, table.size());
	}
}
