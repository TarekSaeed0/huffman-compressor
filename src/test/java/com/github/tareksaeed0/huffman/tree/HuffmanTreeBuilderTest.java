package com.github.tareksaeed0.huffman.tree;

import static com.github.tareksaeed0.TestSupport.ascii;
import static com.github.tareksaeed0.TestSupport.bytes;
import static com.github.tareksaeed0.TestSupport.leafDepths;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.PriorityQueue;
import java.util.Random;
import com.github.tareksaeed0.data.ByteArray;
import com.github.tareksaeed0.huffman.frequency.SymbolFrequencyConsumer;
import com.github.tareksaeed0.huffman.frequency.SymbolFrequencyTable;
import org.junit.jupiter.api.Test;

class HuffmanTreeBuilderTest {
	private static final class StubFrequencyTable
			implements SymbolFrequencyTable {
		private final Map<ByteArray, Long> counts;

		private StubFrequencyTable(Map<ByteArray, Long> counts) {
			this.counts = counts;
		}

		@Override
		public void add(byte[] symbol) {
			throw new UnsupportedOperationException();
		}

		@Override
		public int size() {
			return counts.size();
		}

		@Override
		public void forEach(SymbolFrequencyConsumer consumer) {
			counts.forEach((symbol, frequency) -> consumer
					.accept(symbol.getBytes(), frequency));
		}
	}

	private static Map<ByteArray, Long> counts(long... frequencies) {
		Map<ByteArray, Long> result = new LinkedHashMap<>();
		for (int i = 0; i < frequencies.length; i++) {
			result.put(new ByteArray(bytes(i >>> 8, i)), frequencies[i]);
		}
		return result;
	}

	private static HuffmanTreeNode build(Map<ByteArray, Long> counts)
			throws IOException {
		return HuffmanTreeBuilder.build(new StubFrequencyTable(counts));
	}

	private static long cost(Map<ByteArray, Long> counts,
			HuffmanTreeNode tree) {
		Map<ByteArray, Integer> depths = leafDepths(tree);
		long total = 0;
		for (Map.Entry<ByteArray, Long> entry : counts.entrySet()) {
			total += entry.getValue() * depths.get(entry.getKey());
		}
		return total;
	}

	private static long optimalCost(Map<ByteArray, Long> counts) {
		PriorityQueue<Long> queue = new PriorityQueue<>(counts.values());
		long total = 0;
		while (queue.size() > 1) {
			long merged = queue.remove() + queue.remove();
			total += merged;
			queue.add(merged);
		}
		return total;
	}

	private static void assertFullBinaryTree(HuffmanTreeNode tree) {
		Deque<HuffmanTreeNode> stack = new ArrayDeque<>();
		stack.push(tree);
		while (!stack.isEmpty()) {
			if (stack.pop() instanceof HuffmanTreeInternalNode internal) {
				assertNotNull(internal.getLeft());
				assertNotNull(internal.getRight());
				stack.push(internal.getLeft());
				stack.push(internal.getRight());
			}
		}
	}

	@Test
	void emptyTableGivesNoTree() throws IOException {
		assertNull(build(counts()));
	}

	@Test
	void singleSymbolGivesASingleLeaf() throws IOException {
		HuffmanTreeLeafNode leaf = assertInstanceOf(HuffmanTreeLeafNode.class,
				build(Map.of(new ByteArray(ascii("abc")), 1000L)));

		assertArrayEquals(ascii("abc"), leaf.getSymbol());
	}

	@Test
	void twoSymbolsGiveOneInternalNodeWithTwoLeaves() throws IOException {
		HuffmanTreeInternalNode root = assertInstanceOf(
				HuffmanTreeInternalNode.class, build(counts(5, 2)));

		assertInstanceOf(HuffmanTreeLeafNode.class, root.getLeft());
		assertInstanceOf(HuffmanTreeLeafNode.class, root.getRight());
		assertEquals(counts(5, 2).keySet(), leafDepths(root).keySet());
	}

	@Test
	void frequentSymbolsGetShorterCodes() throws IOException {
		Map<ByteArray, Long> counts = counts(4, 2, 1);
		Map<ByteArray, Integer> depths = leafDepths(build(counts));

		assertEquals(List.of(1, 2, 2),
				counts.keySet().stream().map(depths::get).toList());
	}

	@Test
	void producesAnOptimalCodeForTheTextbookExample() throws IOException {
		Map<ByteArray, Long> counts = counts(5, 9, 12, 13, 16, 45);

		assertEquals(224, cost(counts, build(counts)));
	}

	@Test
	void equalFrequenciesGiveABalancedTree() throws IOException {
		long[] frequencies = new long[256];
		java.util.Arrays.fill(frequencies, 3);

		Map<ByteArray, Integer> depths = leafDepths(build(counts(frequencies)));

		assertEquals(256, depths.size());
		assertTrue(depths.values().stream().allMatch(depth -> depth == 8));
	}

	@Test
	void fibonacciFrequenciesGiveTheMostSkewedTree() throws IOException {
		long[] frequencies = new long[60];
		frequencies[0] = 1;
		frequencies[1] = 1;
		for (int i = 2; i < frequencies.length; i++) {
			frequencies[i] = frequencies[i - 1] + frequencies[i - 2];
		}

		int maxDepth = Collections
				.max(leafDepths(build(counts(frequencies))).values());

		assertEquals(frequencies.length - 1, maxDepth);
	}

	@Test
	void frequenciesBeyondTheIntRangeAreNotTruncated() throws IOException {
		Map<ByteArray, Long> counts = counts(5_000_000_000L, 1, 1);
		Map<ByteArray, Integer> depths = leafDepths(build(counts));

		assertEquals(List.of(1, 2, 2),
				counts.keySet().stream().map(depths::get).toList());
	}

	@Test
	void costDoesNotDependOnIterationOrder() throws IOException {
		Map<ByteArray, Long> counts = counts(7, 1, 1, 3, 3, 9, 2);
		List<ByteArray> keys = new ArrayList<>(counts.keySet());
		Random random = new Random(1);

		for (int round = 0; round < 20; round++) {
			Collections.shuffle(keys, random);
			Map<ByteArray, Long> shuffled = new LinkedHashMap<>();
			keys.forEach(key -> shuffled.put(key, counts.get(key)));

			assertEquals(optimalCost(counts), cost(counts, build(shuffled)));
		}
	}

	@Test
	void randomFrequenciesGiveFullOptimalTrees() throws IOException {
		Random random = new Random(100);

		for (int round = 0; round < 200; round++) {
			long[] frequencies = new long[1 + random.nextInt(300)];
			for (int i = 0; i < frequencies.length; i++) {
				frequencies[i] = 1 + random.nextInt(1000);
			}
			Map<ByteArray, Long> counts = counts(frequencies);

			HuffmanTreeNode tree = build(counts);

			assertFullBinaryTree(tree);
			assertEquals(counts.keySet(), leafDepths(tree).keySet());
			assertEquals(optimalCost(counts), cost(counts, tree));
		}
	}
}
