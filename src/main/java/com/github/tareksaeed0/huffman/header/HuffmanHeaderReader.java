package com.github.tareksaeed0.huffman.header;

import java.io.DataInputStream;
import java.io.EOFException;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;
import com.github.tareksaeed0.huffman.tree.HuffmanTreeInternalNode;
import com.github.tareksaeed0.huffman.tree.HuffmanTreeLeafNode;
import com.github.tareksaeed0.huffman.tree.HuffmanTreeNode;
import com.github.tareksaeed0.io.BitInputStream;

public class HuffmanHeaderReader {
	private final BitInputStream inputStream;

	public HuffmanHeaderReader(BitInputStream input) {
		this.inputStream = Objects.requireNonNull(input);
	}

	public HuffmanHeader read() throws IOException {
		final DataInputStream dataInputStream = new DataInputStream(inputStream);

		long fileSize = dataInputStream.readLong();
		if (fileSize < 0) {
			throw new IOException("Corrupt header, file size must be non-negative");
		}


		int byteGroupSize = dataInputStream.readInt();
		if (byteGroupSize <= 0) {
			throw new IOException("Corrupt header, byte group size must be positive");
		}

		if (fileSize == 0) {
			return new HuffmanHeader(0, byteGroupSize, null);
		}

		HuffmanTreeNode tree = null;
		Deque<HuffmanTreeInternalNode> stack = new ArrayDeque<>();

		do {
			int bit = inputStream.readBit();
			if (bit < 0) {
				throw new EOFException("Unexpected end of file while reading tree");
			}

			HuffmanTreeNode node;
			if (bit == 1) {
				byte[] symbol = inputStream.readNBytes(byteGroupSize);
				if (symbol.length < byteGroupSize) {
					throw new EOFException("Unexpected end of file while reading symbol");
				}

				node = new HuffmanTreeLeafNode(symbol);
			} else {
				node = new HuffmanTreeInternalNode();
			}

			if (stack.isEmpty()) {
				tree = node;
			} else {
				HuffmanTreeInternalNode parent = stack.peek();
				if (parent.getLeft() == null) {
					parent.setLeft(node);
				} else {
					parent.setRight(node);
				}
			}

			if (node instanceof HuffmanTreeInternalNode internal) {
				stack.push(internal);
			}

			while (!stack.isEmpty() && stack.peek().getRight() != null) {
				stack.pop();
			}
		} while (!stack.isEmpty());

		return new HuffmanHeader(fileSize, byteGroupSize, tree);
	}
}
