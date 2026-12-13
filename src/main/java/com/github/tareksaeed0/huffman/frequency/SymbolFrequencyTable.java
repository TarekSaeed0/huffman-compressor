package com.github.tareksaeed0.huffman.frequency;

public interface SymbolFrequencyTable {
	void add(byte[] symbol);

	int size();

	void forEach(SymbolFrequencyConsumer consumer);
}
