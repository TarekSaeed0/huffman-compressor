package com.github.tareksaeed0.huffman.code;

import java.util.HashMap;
import java.util.Map;
import com.github.tareksaeed0.data.BitArray;
import com.github.tareksaeed0.data.ByteArray;

final class ObjectHashMapSymbolCodeTable implements SymbolCodeTable {
	private final Map<ByteArray, BitArray> map;

	public ObjectHashMapSymbolCodeTable(int distinctSymbolCount) {
		if (distinctSymbolCount < 0) {
			throw new IllegalArgumentException(
					"Distinct symbol count must be non-negative");
		}

		map = HashMap.newHashMap(distinctSymbolCount);
	}

	@Override
	public void put(byte[] symbol, BitArray code) {
		map.put(new ByteArray(symbol.clone()), code);
	}

	@Override
	public BitArray get(byte[] symbol) {
		return map.get(new ByteArray(symbol));
	}
}
