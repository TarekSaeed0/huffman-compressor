package com.github.tareksaeed0.huffman.frequency;

import com.github.tareksaeed0.huffman.symbol.SymbolPacker;

final class DirectArraySymbolFrequencyTable implements SymbolFrequencyTable {
	private final int symbolSize;
	private final long[] counts;
	private int size;

	public DirectArraySymbolFrequencyTable(int symbolSize) {
		if (symbolSize <= 0) {
			throw new IllegalArgumentException("Symbol size must be positive");
		}

		if (symbolSize > 2) {
			throw new IllegalArgumentException(
					"Symbol size greater than 2 isn't supported");
		}

		this.symbolSize = symbolSize;
		this.counts = new long[1 << (symbolSize * 8)];
	}

	@Override
	public void add(byte[] symbol) {
		int index = (int) SymbolPacker.pack(symbol, symbolSize);
		if (counts[index] == 0) {
			size++;
		}

		counts[index]++;
	}

	@Override
	public int size() {
		return size;
	}

	@Override
	public void forEach(SymbolFrequencyConsumer consumer) {
		for (int i = 0; i < counts.length; i++) {
			if (counts[i] > 0) {
				consumer.accept(SymbolPacker.unpack(i, symbolSize), counts[i]);
			}
		}
	}
}
