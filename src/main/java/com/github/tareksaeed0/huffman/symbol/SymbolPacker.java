package com.github.tareksaeed0.huffman.symbol;

public final class SymbolPacker {
	private SymbolPacker() {}

	public static long pack(byte[] symbol, int symbolSize) {
		long packedSymbol = 0;
		for (int i = 0; i < symbolSize; i++) {
			packedSymbol = (packedSymbol << 8) | (symbol[i] & 0xFFL);
		}

		return packedSymbol;
	}

	public static byte[] unpack(long packedSymbol, int symbolSize) {
		final byte[] symbol = new byte[symbolSize];
		for (int i = symbolSize - 1; i >= 0; i--) {
			symbol[i] = (byte) packedSymbol;
			packedSymbol >>>= 8;
		}

		return symbol;
	}
}
