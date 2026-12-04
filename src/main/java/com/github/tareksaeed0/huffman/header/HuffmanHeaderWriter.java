package com.github.tareksaeed0.huffman.header;

import java.io.DataOutputStream;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;
import com.github.tareksaeed0.huffman.tree.HuffmanTreeInternalNode;
import com.github.tareksaeed0.huffman.tree.HuffmanTreeLeafNode;
import com.github.tareksaeed0.huffman.tree.HuffmanTreeNode;
import com.github.tareksaeed0.io.BitOutputStream;

public class HuffmanHeaderWriter {
	private final BitOutputStream outputStream;

	public HuffmanHeaderWriter(BitOutputStream output) {
		this.outputStream = Objects.requireNonNull(output);
	}

	public void write(HuffmanHeader header) throws IOException {
		final DataOutputStream dataOutputStream =
				new DataOutputStream(outputStream);

		dataOutputStream.writeLong(header.getFileSize());

		dataOutputStream.writeInt(header.getByteGroupSize());

		if (header.getFileSize() > 0) {
			Deque<HuffmanTreeNode> stack = new ArrayDeque<>();
			stack.push(header.getTree());

			while (!stack.isEmpty()) {
				HuffmanTreeNode current = stack.pop();

				switch (current) {
					case HuffmanTreeInternalNode internal -> {
						outputStream.writeBit(0);
						stack.push(internal.getRight());
						stack.push(internal.getLeft());
					}
					case HuffmanTreeLeafNode leaf -> {
						outputStream.writeBit(1);
						outputStream.write(leaf.getSymbol());
					}
				}
			}
		}
	}
}
