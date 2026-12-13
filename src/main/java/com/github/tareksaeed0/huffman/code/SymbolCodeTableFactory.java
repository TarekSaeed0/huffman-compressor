package com.github.tareksaeed0.huffman.code;

public final class SymbolCodeTableFactory {
	private SymbolCodeTableFactory() {}

	public static SymbolCodeTable create(int symbolSize,
			int distinctSymbolCount) {
		if (symbolSize <= 0) {
			throw new IllegalArgumentException("Symbol size must be positive");
		}

		if (distinctSymbolCount < 0) {
			throw new IllegalArgumentException(
					"Distinct symbol count must be non-negative");
		}


		if (symbolSize <= 2) {
			return new DirectArraySymbolCodeTable(symbolSize);
		}

		if (symbolSize <= 8) {
			return new PrimitiveHashMapSymbolCodeTable(symbolSize,
					distinctSymbolCount);
		}

		return new ObjectHashMapSymbolCodeTable(distinctSymbolCount);
	}
}
