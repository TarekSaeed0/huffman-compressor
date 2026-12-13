package com.github.tareksaeed0.huffman.code;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import java.util.ArrayList;
import java.util.List;
import com.github.tareksaeed0.data.BitArray;
import com.github.tareksaeed0.huffman.symbol.SymbolPacker;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class SymbolCodeTableTest {
	private static byte[] symbol(int value, int symbolSize) {
		byte[] result = new byte[symbolSize];
		byte[] packed = SymbolPacker.unpack(value, 8);
		int length = Math.min(8, symbolSize);
		System.arraycopy(packed, 8 - length, result, symbolSize - length, length);
		return result;
	}

	@Test
	void factoryPicksTheImplementationBySymbolSize() {
		assertInstanceOf(DirectArraySymbolCodeTable.class,
				SymbolCodeTableFactory.create(1, 4));
		assertInstanceOf(DirectArraySymbolCodeTable.class,
				SymbolCodeTableFactory.create(2, 4));
		assertInstanceOf(PrimitiveHashMapSymbolCodeTable.class,
				SymbolCodeTableFactory.create(3, 4));
		assertInstanceOf(PrimitiveHashMapSymbolCodeTable.class,
				SymbolCodeTableFactory.create(8, 4));
		assertInstanceOf(ObjectHashMapSymbolCodeTable.class,
				SymbolCodeTableFactory.create(9, 4));
	}

	@Test
	void invalidArgumentsAreRejected() {
		assertThrows(IllegalArgumentException.class,
				() -> SymbolCodeTableFactory.create(0, 1));
		assertThrows(IllegalArgumentException.class,
				() -> SymbolCodeTableFactory.create(1, -1));
		assertThrows(IllegalArgumentException.class,
				() -> new DirectArraySymbolCodeTable(0));
		assertThrows(IllegalArgumentException.class,
				() -> new DirectArraySymbolCodeTable(3));
		assertThrows(IllegalArgumentException.class,
				() -> new PrimitiveHashMapSymbolCodeTable(0, 1));
		assertThrows(IllegalArgumentException.class,
				() -> new PrimitiveHashMapSymbolCodeTable(9, 1));
		assertThrows(IllegalArgumentException.class,
				() -> new PrimitiveHashMapSymbolCodeTable(3, -1));
		assertThrows(IllegalArgumentException.class,
				() -> new ObjectHashMapSymbolCodeTable(-1));
	}

	@ParameterizedTest
	@ValueSource(ints = {1, 2, 3, 8, 9})
	void emptyTableForAnEmptyInputHoldsNothing(int symbolSize) {
		SymbolCodeTable table = SymbolCodeTableFactory.create(symbolSize, 0);

		assertNull(table.get(new byte[symbolSize]));
	}

	@ParameterizedTest
	@ValueSource(ints = {1, 2, 3, 8, 9})
	void storesAndFindsEveryDeclaredSymbol(int symbolSize) {
		for (int count : new int[] {1, 2, 7, 11, 22, 200}) {
			SymbolCodeTable table =
					SymbolCodeTableFactory.create(symbolSize, count);
			List<BitArray> codes = new ArrayList<>();

			for (int i = 0; i < count; i++) {
				codes.add(new BitArray().add(true));
				table.put(symbol(i, symbolSize), codes.get(i));
			}

			for (int i = 0; i < count; i++) {
				assertSame(codes.get(i), table.get(symbol(i, symbolSize)));
			}
			assertNull(table.get(symbol(count, symbolSize)));
		}
	}

	@ParameterizedTest
	@ValueSource(ints = {1, 2, 3, 8, 9})
	void callerMayReuseTheSymbolBuffer(int symbolSize) {
		SymbolCodeTable table = SymbolCodeTableFactory.create(symbolSize, 2);
		byte[] buffer = new byte[symbolSize];
		BitArray first = new BitArray().add(false);
		BitArray second = new BitArray().add(true);

		buffer[0] = 1;
		table.put(buffer, first);
		buffer[0] = 2;
		table.put(buffer, second);

		assertSame(second, table.get(buffer));
		buffer[0] = 1;
		assertSame(first, table.get(buffer));
	}
}
