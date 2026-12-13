package com.github.tareksaeed0.huffman.tree;

import java.io.IOException;
import java.util.PriorityQueue;
import com.github.tareksaeed0.huffman.frequency.SymbolFrequencyTable;

public final class HuffmanTreeBuilder {
	private record NodeAndFrequency(HuffmanTreeNode node, long frequency)
			implements Comparable<NodeAndFrequency> {
		@Override
		public int compareTo(NodeAndFrequency other) {
			return Long.compare(frequency, other.frequency);
		}
	}

	public static HuffmanTreeNode build(SymbolFrequencyTable table)
			throws IOException {
		if (table.size() == 0) {
			return null;
		}

		PriorityQueue<NodeAndFrequency> queue = new PriorityQueue<>(table.size());
		table.forEach((symbol, frequency) -> queue
				.add(new NodeAndFrequency(new HuffmanTreeLeafNode(symbol), frequency)));

		for (int i = 0; i < table.size() - 1; i++) {
			final NodeAndFrequency left = queue.remove();
			final NodeAndFrequency right = queue.remove();

			queue.add(new NodeAndFrequency(
					new HuffmanTreeInternalNode(left.node(), right.node()),
					left.frequency() + right.frequency()));
		}

		return queue.remove().node();
	}

}
