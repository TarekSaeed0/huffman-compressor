package com.github.tareksaeed0.huffman.header;

import com.github.tareksaeed0.huffman.tree.HuffmanTreeNode;

public class HuffmanHeader {
	private final long fileSize;
	private final int byteGroupSize;
	private final HuffmanTreeNode tree;

	public HuffmanHeader(long fileSize, int byteGroupSize, HuffmanTreeNode tree) {
		if (fileSize < 0) {
			throw new IllegalArgumentException("File size must be non-negative");
		}

		if (byteGroupSize <= 0) {
			throw new IllegalArgumentException("Byte group size must be positive");
		}

		if ((fileSize == 0) != (tree == null)) {
			throw new IllegalArgumentException(
					"Tree must be null if and only if the file size is zero");
		}

		this.byteGroupSize = byteGroupSize;
		this.fileSize = fileSize;
		this.tree = tree;
	}

	public long getFileSize() {
		return fileSize;
	}

	public int getByteGroupSize() {
		return byteGroupSize;
	}

	public HuffmanTreeNode getTree() {
		return tree;
	}
}
