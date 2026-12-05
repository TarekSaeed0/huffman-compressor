package com.github.tareksaeed0.huffman;

import java.io.EOFException;
import java.io.IOException;
import com.github.tareksaeed0.huffman.tree.HuffmanTreeInternalNode;
import com.github.tareksaeed0.huffman.tree.HuffmanTreeLeafNode;
import com.github.tareksaeed0.huffman.tree.HuffmanTreeNode;
import com.github.tareksaeed0.io.BitInputStream;

public class HuffmanDecoder {
	private final HuffmanTreeNode tree;

	public HuffmanDecoder(HuffmanTreeNode tree) {
		this.tree = tree;
	}

	public byte[] decode(BitInputStream bitInputStream) throws IOException {
		HuffmanTreeNode node = tree;

		while (node instanceof HuffmanTreeInternalNode internal) {
			final int bit = bitInputStream.readBit();
			if (bit < 0) {
				throw new EOFException("Unexpected end of file while decoding data");
			}

			node = bit == 0 ? internal.getLeft() : internal.getRight();
		}

		return ((HuffmanTreeLeafNode) node).getSymbol();
	}
}
