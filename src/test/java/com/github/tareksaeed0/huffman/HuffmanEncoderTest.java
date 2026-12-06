package com.github.tareksaeed0.huffman;

import static com.github.tareksaeed0.TestSupport.ascii;
import static com.github.tareksaeed0.TestSupport.bytes;
import static com.github.tareksaeed0.TestSupport.leaf;
import static com.github.tareksaeed0.TestSupport.node;
import static com.github.tareksaeed0.TestSupport.randomBytes;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import com.github.tareksaeed0.data.BitArray;
import com.github.tareksaeed0.huffman.tree.HuffmanTreeBuilder;
import com.github.tareksaeed0.huffman.tree.HuffmanTreeNode;
import org.junit.jupiter.api.Test;

class HuffmanEncoderTest {
	@Test
	void nullTreeEncodesNothing() {
		HuffmanEncoder encoder = new HuffmanEncoder(null);

		assertNull(encoder.encode(bytes(1)));
		assertNull(encoder.encode(new byte[0]));
	}

	@Test
	void lonelyRootLeafGetsAnEmptyCode() {
		HuffmanEncoder encoder = new HuffmanEncoder(leaf('a'));

		BitArray code = encoder.encode(ascii("a"));

		assertNotNull(code);
		assertEquals(0, code.size());
	}

	@Test
	void leftIsZeroAndRightIsOne() {
		HuffmanEncoder encoder =
				new HuffmanEncoder(node(leaf('a'), node(leaf('b'), leaf('c'))));

		assertEquals("0", encoder.encode(ascii("a")).toString());
		assertEquals("10", encoder.encode(ascii("b")).toString());
		assertEquals("11", encoder.encode(ascii("c")).toString());
	}

	@Test
	void unknownSymbolsEncodeToNull() {
		HuffmanEncoder encoder = new HuffmanEncoder(node(leaf('a'), leaf('b')));

		assertNull(encoder.encode(ascii("z")));
		assertNull(encoder.encode(ascii("ab")));
		assertNull(encoder.encode(new byte[0]));
	}

	@Test
	void symbolsAreLookedUpByContentNotIdentity() {
		HuffmanEncoder encoder =
				new HuffmanEncoder(node(leaf('a', 'b'), leaf('c', 'd')));

		assertEquals("0", encoder.encode(new byte[] {'a', 'b'}).toString());
		assertEquals("1", encoder.encode(new byte[] {'c', 'd'}).toString());
		assertNull(encoder.encode(new byte[] {'b', 'a'}));
	}

	@Test
	void handlesDeepLeftAndRightChains() {
		HuffmanEncoder encoder = new HuffmanEncoder(node(leaf('a'),
				node(leaf('b'), node(leaf('c'), node(leaf('d'), leaf('e'))))));

		assertEquals("110", encoder.encode(ascii("c")).toString());
		assertEquals("1110", encoder.encode(ascii("d")).toString());
		assertEquals("1111", encoder.encode(ascii("e")).toString());
	}

	@Test
	void codesAreIndependentCopies() {
		HuffmanEncoder encoder =
				new HuffmanEncoder(node(leaf('a'), node(leaf('b'), leaf('c'))));

		encoder.encode(ascii("b")).add(true).add(true);

		assertEquals("0", encoder.encode(ascii("a")).toString());
		assertEquals("11", encoder.encode(ascii("c")).toString());
	}

	@Test
	void codesFromABuiltTreeArePrefixFree() throws IOException {
		Random random = new Random(11);
		byte[] data = randomBytes(random, 3000, 40);
		HuffmanTreeNode tree =
				new HuffmanTreeBuilder(1).build(new ByteArrayInputStream(data));
		HuffmanEncoder encoder = new HuffmanEncoder(tree);

		List<String> codes = new ArrayList<>();
		for (int value = 0; value < 40; value++) {
			BitArray code = encoder.encode(bytes(value));
			if (code != null) {
				codes.add(code.toString());
			}
		}

		for (int i = 0; i < codes.size(); i++) {
			for (int j = 0; j < codes.size(); j++) {
				if (i != j) {
					assertFalse(codes.get(j).startsWith(codes.get(i)),
							codes.get(i) + " is a prefix of " + codes.get(j));
				}
			}
		}
		assertTrue(codes.size() > 1);
	}

	@Test
	void everyGroupOfTheInputHasACode() throws IOException {
		byte[] data = randomBytes(new Random(2), 1000, 9);
		HuffmanTreeNode tree =
				new HuffmanTreeBuilder(3).build(new ByteArrayInputStream(data));
		HuffmanEncoder encoder = new HuffmanEncoder(tree);

		for (int i = 0; i + 3 <= data.length; i += 3) {
			byte[] group = {data[i], data[i + 1], data[i + 2]};
			assertNotNull(encoder.encode(group));
		}
	}
}
