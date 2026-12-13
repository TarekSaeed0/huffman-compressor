package com.github.tareksaeed0.huffman.code;

import com.github.tareksaeed0.data.BitArray;

public interface SymbolCodeTable {
	void put(byte[] symbol, BitArray code);

	BitArray get(byte[] symbol);
}
