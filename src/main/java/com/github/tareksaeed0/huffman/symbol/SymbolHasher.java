package com.github.tareksaeed0.huffman.symbol;

public final class SymbolHasher {
	private SymbolHasher() {}

	public static int hash(long packedSymbol) {
		long hash = packedSymbol;
		hash ^= hash >>> 33;
		hash *= 0xff51afd7ed558ccdL;
		hash ^= hash >>> 33;
		hash *= 0xc4ceb9fe1a85ec53L;
		hash ^= hash >>> 33;
		return (int) hash;
	}
}
