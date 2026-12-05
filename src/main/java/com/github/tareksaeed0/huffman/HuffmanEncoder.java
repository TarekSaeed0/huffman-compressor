package com.github.tareksaeed0.huffman;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import com.github.tareksaeed0.data.BitArray;
import com.github.tareksaeed0.data.ByteArray;
import com.github.tareksaeed0.huffman.tree.HuffmanTreeInternalNode;
import com.github.tareksaeed0.huffman.tree.HuffmanTreeLeafNode;
import com.github.tareksaeed0.huffman.tree.HuffmanTreeNode;


public class HuffmanEncoder {
	private final Map<ByteArray, BitArray> codes = new HashMap<>();

	private record NodeAndCode(HuffmanTreeNode node, BitArray code) {
	}

	public HuffmanEncoder(HuffmanTreeNode tree) {
		if (tree != null) {
			Deque<NodeAndCode> stack = new ArrayDeque<>();
			stack.push(new NodeAndCode(tree, new BitArray()));

			while (!stack.isEmpty()) {
				NodeAndCode current = stack.pop();

				switch (current.node()) {
					case HuffmanTreeInternalNode internal -> {
						stack.push(new NodeAndCode(internal.getRight(),
								current.code().clone().add(true)));
						stack.push(new NodeAndCode(internal.getLeft(),
								current.code().clone().add(false)));
					}
					case HuffmanTreeLeafNode leaf -> {
						codes.put(new ByteArray(leaf.getSymbol()), current.code());
					}
				}
			}
		}
	}

	public BitArray encode(byte[] symbol) {
		return codes.get(new ByteArray(symbol));
	}
}
