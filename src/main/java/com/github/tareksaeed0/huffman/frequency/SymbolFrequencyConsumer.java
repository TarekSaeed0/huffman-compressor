package com.github.tareksaeed0.huffman.frequency;

@FunctionalInterface
public interface SymbolFrequencyConsumer {
	void accept(byte[] symbol, long frequency);
}
