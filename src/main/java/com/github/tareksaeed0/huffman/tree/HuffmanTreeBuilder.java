package com.github.tareksaeed0.huffman.tree;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.PriorityQueue;
import com.github.tareksaeed0.data.ByteArray;
import com.github.tareksaeed0.io.ByteGroupReader;



public class HuffmanTreeBuilder {
	private final int symbolSize;

	public HuffmanTreeBuilder(int symbolSize) {
		this.symbolSize = symbolSize;
	}

	private record NodeAndFrequency(HuffmanTreeNode node, long frequency)
			implements Comparable<NodeAndFrequency> {
		@Override
		public int compareTo(NodeAndFrequency other) {
			return Long.compare(frequency, other.frequency);
		}
	}

	public HuffmanTreeNode build(InputStream input) throws IOException {
		Map<ByteArray, Long> symbolFrequency = new HashMap<>();

		ByteGroupReader reader = new ByteGroupReader(input, symbolSize);
		byte[] group;
		while ((group = reader.read()) != null) {
			symbolFrequency.merge(new ByteArray(group.clone()), 1L, Long::sum);
		}

		if (symbolFrequency.isEmpty()) {
			return null;
		}

		PriorityQueue<NodeAndFrequency> queue =
				new PriorityQueue<>(symbolFrequency.size());
		for (Map.Entry<ByteArray, Long> entry : symbolFrequency.entrySet()) {
			queue.add(new NodeAndFrequency(
					new HuffmanTreeLeafNode(entry.getKey().getBytes()),
					entry.getValue()));
		}

		for (int i = 0; i < symbolFrequency.size() - 1; i++) {
			final NodeAndFrequency left = queue.remove();
			final NodeAndFrequency right = queue.remove();

			queue.add(new NodeAndFrequency(
					new HuffmanTreeInternalNode(left.node(), right.node()),
					left.frequency() + right.frequency()));
		}

		return queue.remove().node();
	}
}
