package com.github.tareksaeed0.huffman;

import static com.github.tareksaeed0.TestSupport.ascii;
import static com.github.tareksaeed0.TestSupport.bytes;
import static com.github.tareksaeed0.TestSupport.leaf;
import static com.github.tareksaeed0.TestSupport.node;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import java.util.ArrayList;
import java.util.List;
import com.github.tareksaeed0.data.BitArray;
import com.github.tareksaeed0.huffman.tree.HuffmanTreeLeafNode;
import com.github.tareksaeed0.huffman.tree.HuffmanTreeNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class HuffmanEncoderTest {
	@Test
	void nullTreeEncodesNothing() {
		HuffmanEncoder encoder = new HuffmanEncoder(null, 1, 0);

		assertNull(encoder.encode(bytes(1)));
	}

	@Test
	void lonelyRootLeafGetsAnEmptyCode() {
		HuffmanEncoder encoder = new HuffmanEncoder(leaf('a'), 1, 1);

		BitArray code = encoder.encode(ascii("a"));

		assertNotNull(code);
		assertEquals(0, code.size());
	}

	@Test
	void leftIsZeroAndRightIsOne() {
		HuffmanEncoder encoder =
				new HuffmanEncoder(node(leaf('a'), node(leaf('b'), leaf('c'))), 1, 3);

		assertEquals("0", encoder.encode(ascii("a")).toString());
		assertEquals("10", encoder.encode(ascii("b")).toString());
		assertEquals("11", encoder.encode(ascii("c")).toString());
	}

	@Test
	void unknownSymbolsEncodeToNull() {
		HuffmanEncoder encoder = new HuffmanEncoder(node(leaf('a'), leaf('b')), 1, 2);

		assertNull(encoder.encode(ascii("z")));
	}

	@Test
	void symbolsAreLookedUpByContentNotIdentity() {
		HuffmanEncoder encoder =
				new HuffmanEncoder(node(leaf('a', 'b'), leaf('c', 'd')), 2, 2);

		assertEquals("0", encoder.encode(new byte[] {'a', 'b'}).toString());
		assertEquals("1", encoder.encode(new byte[] {'c', 'd'}).toString());
		assertNull(encoder.encode(new byte[] {'b', 'a'}));
	}

	@Test
	void handlesDeepLeftAndRightChains() {
		HuffmanEncoder encoder = new HuffmanEncoder(node(leaf('a'),
				node(leaf('b'), node(leaf('c'), node(leaf('d'), leaf('e'))))), 1,
				5);

		assertEquals("110", encoder.encode(ascii("c")).toString());
		assertEquals("1110", encoder.encode(ascii("d")).toString());
		assertEquals("1111", encoder.encode(ascii("e")).toString());
	}

	@Test
	void codesAreIndependentCopies() {
		HuffmanEncoder encoder =
				new HuffmanEncoder(node(leaf('a'), node(leaf('b'), leaf('c'))), 1, 3);

		encoder.encode(ascii("b")).add(true).add(true);

		assertEquals("0", encoder.encode(ascii("a")).toString());
		assertEquals("11", encoder.encode(ascii("c")).toString());
	}

	@Test
	void codesArePrefixFree() {
		HuffmanEncoder encoder = new HuffmanEncoder(node(
				node(leaf('a'), node(leaf('b'), leaf('c'))),
				node(leaf('d'), leaf('e'))), 1, 5);

		List<String> codes = new ArrayList<>();
		for (char symbol : "abcde".toCharArray()) {
			codes.add(encoder.encode(bytes(symbol)).toString());
		}

		for (int i = 0; i < codes.size(); i++) {
			for (int j = 0; j < codes.size(); j++) {
				if (i != j) {
					assertFalse(codes.get(j).startsWith(codes.get(i)),
							codes.get(i) + " is a prefix of " + codes.get(j));
				}
			}
		}
	}

	@ParameterizedTest
	@ValueSource(ints = {1, 2, 3, 8, 9, 12})
	void everyLeafHasACodeForEverySymbolSize(int symbolSize) {
		byte[][] symbols = new byte[50][symbolSize];
		for (int i = 0; i < symbols.length; i++) {
			symbols[i][symbolSize - 1] = (byte) i;
		}

		HuffmanTreeNode tree = new HuffmanTreeLeafNode(symbols[0]);
		for (int i = 1; i < symbols.length; i++) {
			tree = node(new HuffmanTreeLeafNode(symbols[i]), tree);
		}

		HuffmanEncoder encoder =
				new HuffmanEncoder(tree, symbolSize, symbols.length);

		assertEquals("0", encoder.encode(symbols[49]).toString());
		assertEquals("1".repeat(49), encoder.encode(symbols[0]).toString());
		for (byte[] symbol : symbols) {
			assertNotNull(encoder.encode(symbol));
		}
	}
}
