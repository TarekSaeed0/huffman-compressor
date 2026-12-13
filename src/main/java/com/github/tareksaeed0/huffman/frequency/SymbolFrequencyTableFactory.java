package com.github.tareksaeed0.huffman.frequency;

public final class SymbolFrequencyTableFactory {
	private SymbolFrequencyTableFactory() {}

	public static SymbolFrequencyTable create(int symbolSize) {
		if (symbolSize <= 0) {
			throw new IllegalArgumentException("Symbol size must be positive");
		}

		if (symbolSize <= 2) {
			return new DirectArraySymbolFrequencyTable(symbolSize);
		}

		if (symbolSize <= 8) {
			return new PrimitiveHashMapSymbolFrequencyTable(symbolSize);
		}

		return new ObjectHashMapSymbolFrequencyTable();
	}
}
