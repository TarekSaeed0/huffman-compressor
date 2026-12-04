package com.github.tareksaeed0.huffman.tree;

import java.util.Objects;

public final class HuffmanTreeLeafNode extends HuffmanTreeNode {
	private final byte[] symbol;

	public HuffmanTreeLeafNode(byte[] symbol) {
		this.symbol = Objects.requireNonNull(symbol);
	}

	public byte[] getSymbol() {
		return symbol;
	}
}

