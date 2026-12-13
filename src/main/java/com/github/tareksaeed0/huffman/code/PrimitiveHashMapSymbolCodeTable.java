package com.github.tareksaeed0.huffman.code;

import com.github.tareksaeed0.data.BitArray;
import com.github.tareksaeed0.huffman.symbol.SymbolHasher;
import com.github.tareksaeed0.huffman.symbol.SymbolPacker;

final class PrimitiveHashMapSymbolCodeTable implements SymbolCodeTable {
	private static final float MAXIMUM_LOAD_FACTOR = 0.7f;

	private final int symbolSize;

	private long[] packedSymbols;
	private BitArray[] codes;

	private int slotMask;

	public PrimitiveHashMapSymbolCodeTable(int symbolSize,
			int distinctSymbolCount) {
		if (symbolSize <= 0) {
			throw new IllegalArgumentException("Symbol size must be positive");
		}

		if (symbolSize > 8) {
			throw new IllegalArgumentException(
					"Symbol size greater than 8 isn't supported");
		}

		if (distinctSymbolCount < 0) {
			throw new IllegalArgumentException(
					"Distinct symbol count must be non-negative");
		}

		int initialCapacity =
				(int) Math.ceil(distinctSymbolCount / MAXIMUM_LOAD_FACTOR);
		initialCapacity = initialCapacity == 0 ? 1
				: Integer.highestOneBit(initialCapacity - 1) << 1;

		this.symbolSize = symbolSize;
		this.packedSymbols = new long[initialCapacity];
		this.codes = new BitArray[initialCapacity];
		this.slotMask = initialCapacity - 1;
	}

	@Override
	public void put(byte[] symbol, BitArray code) {
		final long packedSymbol = SymbolPacker.pack(symbol, symbolSize);

		final int slot = findSlot(packedSymbol);

		packedSymbols[slot] = packedSymbol;
		codes[slot] = code;
	}

	@Override
	public BitArray get(byte[] symbol) {
		final long packedSymbol = SymbolPacker.pack(symbol, symbolSize);

		final int slot = findSlot(packedSymbol);

		return codes[slot];
	}

	private int findSlot(long packedSymbol) {
		int slot = SymbolHasher.hash(packedSymbol) & slotMask;
		while (codes[slot] != null && packedSymbols[slot] != packedSymbol) {
			slot = (slot + 1) & slotMask;
		}

		return slot;
	}
}
