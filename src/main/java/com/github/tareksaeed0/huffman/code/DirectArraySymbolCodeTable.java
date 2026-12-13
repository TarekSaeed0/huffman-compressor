package com.github.tareksaeed0.huffman.code;

import com.github.tareksaeed0.data.BitArray;
import com.github.tareksaeed0.huffman.symbol.SymbolPacker;

final class DirectArraySymbolCodeTable implements SymbolCodeTable {
	private final int symbolSize;
	private final BitArray[] codes;

	public DirectArraySymbolCodeTable(int symbolSize) {
		if (symbolSize <= 0) {
			throw new IllegalArgumentException("Symbol size must be positive");
		}

		if (symbolSize > 2) {
			throw new IllegalArgumentException(
					"Symbol size greater than 2 isn't supported");
		}

		this.symbolSize = symbolSize;
		this.codes = new BitArray[1 << (symbolSize * 8)];
	}

	@Override
	public void put(byte[] symbol, BitArray code) {
		int index = (int) SymbolPacker.pack(symbol, symbolSize);

		codes[index] = code;
	}

	@Override
	public BitArray get(byte[] symbol) {
		int index = (int) SymbolPacker.pack(symbol, symbolSize);

		return codes[index];
	}
}
