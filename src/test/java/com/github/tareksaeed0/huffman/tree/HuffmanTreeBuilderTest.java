package com.github.tareksaeed0.huffman.tree;

import static com.github.tareksaeed0.TestSupport.ascii;
import static com.github.tareksaeed0.TestSupport.bytes;
import static com.github.tareksaeed0.TestSupport.leafDepths;
import static com.github.tareksaeed0.TestSupport.randomBytes;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import com.github.tareksaeed0.data.ByteArray;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class HuffmanTreeBuilderTest {
	private static HuffmanTreeNode build(byte[] data, int groupSize)
			throws IOException {
		return new HuffmanTreeBuilder(groupSize)
				.build(new ByteArrayInputStream(data));
	}

	private static Map<ByteArray, Long> frequencies(byte[] data, int groupSize) {
		Map<ByteArray, Long> result = new HashMap<>();
		for (int i = 0; i < data.length; i += groupSize) {
			byte[] group = new byte[groupSize];
			System.arraycopy(data, i, group, 0, Math.min(groupSize, data.length - i));
			result.merge(new ByteArray(group), 1L, Long::sum);
		}
		return result;
	}

	private static long encodedBits(byte[] data, int groupSize,
			HuffmanTreeNode tree) {
		Map<ByteArray, Integer> depths = leafDepths(tree);
		long total = 0;
		for (Map.Entry<ByteArray, Long> entry : frequencies(data, groupSize)
				.entrySet()) {
			total += entry.getValue() * depths.get(entry.getKey());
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

	private static double kraftSum(HuffmanTreeNode tree) {
		double sum = 0;
		for (int depth : leafDepths(tree).values()) {
			sum += Math.pow(2, -depth);
		}
		return sum;
	}

	@Test
	void emptyInputGivesNoTree() throws IOException {
		assertNull(build(new byte[0], 1));
		assertNull(build(new byte[0], 4));
	}

	@Test
	void singleByteGivesASingleLeaf() throws IOException {
		HuffmanTreeLeafNode leaf =
				assertInstanceOf(HuffmanTreeLeafNode.class, build(bytes(42), 1));

		assertArrayEquals(bytes(42), leaf.getSymbol());
	}

	@Test
	void oneRepeatedSymbolGivesASingleLeaf() throws IOException {
		byte[] data = new byte[1000];
		java.util.Arrays.fill(data, (byte) 7);

		HuffmanTreeLeafNode leaf =
				assertInstanceOf(HuffmanTreeLeafNode.class, build(data, 1));

		assertArrayEquals(bytes(7), leaf.getSymbol());
	}

	@Test
	void twoDistinctSymbolsGiveOneInternalNodeWithTwoLeaves() throws IOException {
		HuffmanTreeInternalNode root = assertInstanceOf(
				HuffmanTreeInternalNode.class, build(ascii("aabaaab"), 1));

		assertInstanceOf(HuffmanTreeLeafNode.class, root.getLeft());
		assertInstanceOf(HuffmanTreeLeafNode.class, root.getRight());
		assertEquals(2, leafDepths(root).size());
	}

	@Test
	void frequentSymbolsGetShorterCodes() throws IOException {
		HuffmanTreeNode tree = build(ascii("aaaabbc"), 1);
		Map<ByteArray, Integer> depths = leafDepths(tree);

		assertEquals(1, depths.get(new ByteArray(ascii("a"))));
		assertEquals(2, depths.get(new ByteArray(ascii("b"))));
		assertEquals(2, depths.get(new ByteArray(ascii("c"))));
	}

	@Test
	void producesAnOptimalCodeForTheTextbookExample() throws IOException {
		int[] counts = {5, 9, 12, 13, 16, 45};
		ByteArrayOutputStream data = new ByteArrayOutputStream();
		for (int symbol = 0; symbol < counts.length; symbol++) {
			for (int i = 0; i < counts[symbol]; i++) {
				data.write('a' + symbol);
			}
		}
		byte[] shuffled = data.toByteArray();
		Random random = new Random(1);
		for (int i = shuffled.length - 1; i > 0; i--) {
			int j = random.nextInt(i + 1);
			byte tmp = shuffled[i];
			shuffled[i] = shuffled[j];
			shuffled[j] = tmp;
		}

		HuffmanTreeNode tree = build(shuffled, 1);

		assertEquals(224, encodedBits(shuffled, 1, tree));
	}

	@Test
	void equalFrequenciesGiveABalancedTree() throws IOException {
		byte[] data = new byte[256 * 3];
		for (int i = 0; i < data.length; i++) {
			data[i] = (byte) (i % 256);
		}

		HuffmanTreeNode tree = build(data, 1);

		Map<ByteArray, Integer> depths = leafDepths(tree);
		assertEquals(256, depths.size());
		for (int depth : depths.values()) {
			assertEquals(8, depth);
		}
	}

	@Test
	void fibonacciFrequenciesGiveTheMostSkewedTree() throws IOException {
		int symbols = 15;
		ByteArrayOutputStream data = new ByteArrayOutputStream();
		int previous = 1, current = 1;
		for (int symbol = 0; symbol < symbols; symbol++) {
			for (int i = 0; i < previous; i++) {
				data.write(symbol);
			}
			int next = previous + current;
			previous = current;
			current = next;
		}

		HuffmanTreeNode tree = build(data.toByteArray(), 1);

		int maxDepth = leafDepths(tree).values().stream()
				.mapToInt(Integer::intValue).max().getAsInt();
		assertEquals(symbols - 1, maxDepth);
		assertEquals(1.0, kraftSum(tree), 1e-12);
	}

	@Test
	void multiByteGroupsBecomeMultiByteSymbols() throws IOException {
		HuffmanTreeNode tree = build(ascii("ababcdabcd"), 2);

		Map<ByteArray, Integer> depths = leafDepths(tree);
		assertEquals(2, depths.size());
		assertTrue(depths.containsKey(new ByteArray(ascii("ab"))));
		assertTrue(depths.containsKey(new ByteArray(ascii("cd"))));
	}

	@Test
	void identicalGroupsCollapseToOneLeaf() throws IOException {
		HuffmanTreeLeafNode leaf = assertInstanceOf(HuffmanTreeLeafNode.class,
				build(ascii("abababab"), 2));

		assertArrayEquals(ascii("ab"), leaf.getSymbol());
	}

	@Test
	void incompleteFinalGroupIsPaddedWithZeros() throws IOException {
		Map<ByteArray, Integer> depths = leafDepths(build(ascii("abc"), 2));

		assertEquals(2, depths.size());
		assertTrue(depths.containsKey(new ByteArray(ascii("ab"))));
		assertTrue(depths.containsKey(new ByteArray(bytes('c', 0))));
	}

	@Test
	void groupSizeLargerThanInputGivesOnePaddedLeaf() throws IOException {
		HuffmanTreeLeafNode leaf =
				assertInstanceOf(HuffmanTreeLeafNode.class, build(ascii("abc"), 10));

		assertArrayEquals(bytes('a', 'b', 'c', 0, 0, 0, 0, 0, 0, 0),
				leaf.getSymbol());
	}

	@Test
	void symbolsWithTheSameBytesInADifferentOrderAreDistinct()
			throws IOException {
		Map<ByteArray, Integer> depths = leafDepths(build(ascii("abbaab"), 2));

		assertEquals(2, depths.size());
		assertTrue(depths.containsKey(new ByteArray(ascii("ab"))));
		assertTrue(depths.containsKey(new ByteArray(ascii("ba"))));
	}

	@Test
	void zeroBytesAreOrdinarySymbols() throws IOException {
		Map<ByteArray, Integer> depths = leafDepths(build(new byte[] {0, 0, 1}, 1));

		assertEquals(2, depths.size());
		assertTrue(depths.containsKey(new ByteArray(bytes(0))));
	}

	@Test
	void everyLeafSymbolHasTheGroupSize() throws IOException {
		byte[] data = randomBytes(new Random(5), 1001, 6);

		for (ByteArray symbol : leafDepths(build(data, 4)).keySet()) {
			assertEquals(4, symbol.length());
		}
	}

	@ParameterizedTest
	@ValueSource(ints = {1, 2, 3, 4, 5})
	void randomDataYieldsAFullPrefixTreeWithAllDistinctGroups(int groupSize)
			throws IOException {
		Random random = new Random(100 + groupSize);

		for (int round = 0; round < 30; round++) {
			byte[] data =
					randomBytes(random, 1 + random.nextInt(400), 2 + random.nextInt(5));

			HuffmanTreeNode tree = build(data, groupSize);

			assertFullBinaryTree(tree);
			assertEquals(frequencies(data, groupSize).keySet(),
					leafDepths(tree).keySet());
			if (leafDepths(tree).size() > 1) {
				assertEquals(1.0, kraftSum(tree), 1e-12);
			}
		}
	}

	@ParameterizedTest
	@ValueSource(ints = {1, 2, 3})
	void moreFrequentGroupsNeverGetLongerCodes(int groupSize) throws IOException {
		Random random = new Random(900 + groupSize);

		for (int round = 0; round < 30; round++) {
			byte[] data = new byte[300 + random.nextInt(300)];
			for (int i = 0; i < data.length; i++) {
				data[i] =
						(byte) (int) Math.min(15, Math.abs(random.nextGaussian()) * 4);
			}

			HuffmanTreeNode tree = build(data, groupSize);
			Map<ByteArray, Integer> depths = leafDepths(tree);
			Map<ByteArray, Long> counts = frequencies(data, groupSize);

			for (ByteArray x : counts.keySet()) {
				for (ByteArray y : counts.keySet()) {
					if (counts.get(x) > counts.get(y)) {
						assertTrue(depths.get(x) <= depths.get(y),
								"more frequent symbol has longer code");
					}
				}
			}
		}
	}

	@Test
	void builtCodeIsNeverWorseThanFixedLengthCode() throws IOException {
		Random random = new Random(3);
		byte[] data = randomBytes(random, 5000, 37);

		HuffmanTreeNode tree = build(data, 1);

		assertTrue(encodedBits(data, 1, tree) <= 6L * data.length);
	}

	@Test
	void doesNotCloseOrRewindTheStreamBeyondReadingIt() throws IOException {
		ByteArrayInputStream stream = new ByteArrayInputStream(ascii("abcabc"));

		new HuffmanTreeBuilder(2).build(stream);

		assertEquals(0, stream.available());
	}
}
