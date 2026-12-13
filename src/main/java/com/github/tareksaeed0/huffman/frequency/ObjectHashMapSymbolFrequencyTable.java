package com.github.tareksaeed0.huffman.frequency;

import java.util.HashMap;
import java.util.Map;
import com.github.tareksaeed0.data.ByteArray;

final class ObjectHashMapSymbolFrequencyTable implements SymbolFrequencyTable {
	private final Map<ByteArray, Long> map = new HashMap<>();

	@Override
	public void add(byte[] symbol) {
		map.merge(new ByteArray(symbol.clone()), 1L, Long::sum);
	}

	@Override
	public int size() {
		return map.size();
	}

	@Override
	public void forEach(SymbolFrequencyConsumer consumer) {
		for (Map.Entry<ByteArray, Long> entry : map.entrySet()) {
			consumer.accept(entry.getKey().getBytes(), entry.getValue());
		}
	}
}
