package com.github.tareksaeed0.huffman.frequency;

import com.github.tareksaeed0.huffman.symbol.SymbolHasher;
import com.github.tareksaeed0.huffman.symbol.SymbolPacker;

final class PrimitiveHashMapSymbolFrequencyTable
		implements SymbolFrequencyTable {
	private static final int INITIAL_CAPACITY = 1024;
	private static final float MAXIMUM_LOAD_FACTOR = 0.7f;
	private static final int MAXIMUM_CAPACITY = 1 << 30;
	private static final int ENTRY_SIZE = 2;

	private final int symbolSize;

	private long[] entries;

	private int size;
	private int slotMask;
	private int resizeThreshold;

	public PrimitiveHashMapSymbolFrequencyTable(int symbolSize) {
		if (symbolSize <= 0) {
			throw new IllegalArgumentException("Symbol size must be positive");
		}

		if (symbolSize > 8) {
			throw new IllegalArgumentException(
					"Symbol size greater than 8 isn't supported");
		}

		this.symbolSize = symbolSize;
		this.entries = new long[ENTRY_SIZE * INITIAL_CAPACITY];
		this.size = 0;
		this.slotMask = INITIAL_CAPACITY - 1;
		this.resizeThreshold = (int) (INITIAL_CAPACITY * MAXIMUM_LOAD_FACTOR);
	}

	@Override
	public void add(byte[] symbol) {
		final long packedSymbol = SymbolPacker.pack(symbol, symbolSize);

		final int symbolIndex = findSymbolIndex(packedSymbol);
		final int countIndex = symbolIndex + 1;

		if (entries[countIndex] == 0) {
			entries[symbolIndex] = packedSymbol;
			entries[countIndex] = 1;

			size++;
			if (size > resizeThreshold) {
				resize();
			}
		} else {
			entries[countIndex]++;
		}
	}

	@Override
	public int size() {
		return size;
	}

	@Override
	public void forEach(SymbolFrequencyConsumer consumer) {
		for (int symbolIndex = 0; symbolIndex < entries.length; symbolIndex +=
				ENTRY_SIZE) {
			final long count = entries[symbolIndex + 1];

			if (count != 0) {
				consumer.accept(SymbolPacker.unpack(entries[symbolIndex], symbolSize),
						count);
			}
		}
	}

	private int findSymbolIndex(long packedSymbol) {
		int slot = SymbolHasher.hash(packedSymbol) & slotMask;
		int symbolIndex = ENTRY_SIZE * slot;

		while (entries[symbolIndex + 1] != 0
				&& entries[symbolIndex] != packedSymbol) {
			slot = (slot + 1) & slotMask;
			symbolIndex = slot * ENTRY_SIZE;
		}

		return symbolIndex;
	}

	private void resize() {
		final int oldCapacity = entries.length / ENTRY_SIZE;
		if (oldCapacity >= MAXIMUM_CAPACITY) {
			throw new IllegalStateException(
					"New capacity would exceed the maximum capacity");
		}

		final int newCapacity = oldCapacity * 2;
		final long[] oldEntries = entries;

		entries = new long[newCapacity * ENTRY_SIZE];
		slotMask = newCapacity - 1;
		resizeThreshold = (int) (newCapacity * MAXIMUM_LOAD_FACTOR);

		for (int oldSymbolIndex =
				0; oldSymbolIndex < oldEntries.length; oldSymbolIndex += ENTRY_SIZE) {
			final long count = oldEntries[oldSymbolIndex + 1];

			if (count == 0) {
				continue;
			}

			final long packedSymbol = oldEntries[oldSymbolIndex];

			int slot = SymbolHasher.hash(packedSymbol) & slotMask;
			int symbolIndex = ENTRY_SIZE * slot;
			while (entries[symbolIndex + 1] != 0) {
				slot = (slot + 1) & slotMask;
				symbolIndex = ENTRY_SIZE * slot;
			}

			final int newSymbolIndex = symbolIndex;
			entries[newSymbolIndex] = packedSymbol;
			entries[newSymbolIndex + 1] = count;
		}
	}
}
