package com.github.tareksaeed0.huffman;

import java.util.ArrayDeque;
import java.util.Deque;
import com.github.tareksaeed0.data.BitArray;
import com.github.tareksaeed0.huffman.code.SymbolCodeTable;
import com.github.tareksaeed0.huffman.code.SymbolCodeTableFactory;
import com.github.tareksaeed0.huffman.tree.HuffmanTreeInternalNode;
import com.github.tareksaeed0.huffman.tree.HuffmanTreeLeafNode;
import com.github.tareksaeed0.huffman.tree.HuffmanTreeNode;


public class HuffmanEncoder {
	private final SymbolCodeTable table;

	private record NodeAndCode(HuffmanTreeNode node, BitArray code) {
	}

	public HuffmanEncoder(HuffmanTreeNode tree, int symbolSize,
			int distinctSymbolCount) {
		table = SymbolCodeTableFactory.create(symbolSize, distinctSymbolCount);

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
						table.put(leaf.getSymbol(), current.code());
					}
				}
			}
		}
	}

	public BitArray encode(byte[] symbol) {
		return table.get(symbol);
	}
}
