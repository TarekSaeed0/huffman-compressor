package com.github.tareksaeed0.huffman;

import static com.github.tareksaeed0.TestSupport.ascii;
import static com.github.tareksaeed0.TestSupport.bitStream;
import static com.github.tareksaeed0.TestSupport.leaf;
import static com.github.tareksaeed0.TestSupport.node;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import java.io.EOFException;
import java.io.IOException;
import com.github.tareksaeed0.huffman.tree.HuffmanTreeLeafNode;
import com.github.tareksaeed0.huffman.tree.HuffmanTreeNode;
import com.github.tareksaeed0.io.BitInputStream;
import org.junit.jupiter.api.Test;

class HuffmanDecoderTest {
	private final HuffmanTreeNode tree =
			node(leaf('a'), node(leaf('b'), leaf('c')));

	@Test
	void decodesEachCodeword() throws IOException {
		HuffmanDecoder decoder = new HuffmanDecoder(tree);

		assertArrayEquals(ascii("a"), decoder.decode(bitStream("0")));
		assertArrayEquals(ascii("b"), decoder.decode(bitStream("10")));
		assertArrayEquals(ascii("c"), decoder.decode(bitStream("11")));
	}

	@Test
	void decodesConsecutiveSymbolsFromOneStream() throws IOException {
		HuffmanDecoder decoder = new HuffmanDecoder(tree);
		BitInputStream bits = bitStream("0" + "10" + "11" + "0" + "0");

		assertArrayEquals(ascii("a"), decoder.decode(bits));
		assertArrayEquals(ascii("b"), decoder.decode(bits));
		assertArrayEquals(ascii("c"), decoder.decode(bits));
		assertArrayEquals(ascii("a"), decoder.decode(bits));
		assertArrayEquals(ascii("a"), decoder.decode(bits));
	}

	@Test
	void codewordMayStraddleAByteBoundary() throws IOException {
		HuffmanDecoder decoder = new HuffmanDecoder(tree);
		BitInputStream bits = bitStream("0000000" + "11");

		for (int i = 0; i < 7; i++) {
			assertArrayEquals(ascii("a"), decoder.decode(bits));
		}
		assertArrayEquals(ascii("c"), decoder.decode(bits));
	}

	@Test
	void lonelyLeafConsumesNoBits() throws IOException {
		HuffmanTreeLeafNode only = leaf('x', 'y');
		HuffmanDecoder decoder = new HuffmanDecoder(only);
		BitInputStream empty = bitStream("");

		assertSame(only.getSymbol(), decoder.decode(empty));
		assertArrayEquals(ascii("xy"), decoder.decode(empty));
	}

	@Test
	void lonelyLeafLeavesTheStreamUntouched() throws IOException {
		HuffmanDecoder decoder = new HuffmanDecoder(leaf('x'));
		BitInputStream bits = bitStream("1");

		decoder.decode(bits);

		assertEquals(1, bits.readBit());
	}

	@Test
	void emptyStreamWithInternalRootIsAnError() {
		HuffmanDecoder decoder = new HuffmanDecoder(tree);

		assertThrows(EOFException.class, () -> decoder.decode(bitStream("")));
	}

	@Test
	void streamEndingMidCodewordIsAnError() throws IOException {
		HuffmanDecoder decoder = new HuffmanDecoder(tree);
		BitInputStream bits = bitStream("0000000" + "1");

		for (int i = 0; i < 7; i++) {
			decoder.decode(bits);
		}

		assertThrows(EOFException.class, () -> decoder.decode(bits));
	}

	@Test
	void decodesMultiByteSymbols() throws IOException {
		HuffmanDecoder decoder =
				new HuffmanDecoder(node(leaf(1, 2, 3), leaf(4, 5, 6)));
		BitInputStream bits = bitStream("01");

		assertArrayEquals(new byte[] {1, 2, 3}, decoder.decode(bits));
		assertArrayEquals(new byte[] {4, 5, 6}, decoder.decode(bits));
	}

	@Test
	void decodesVeryDeepTrees() throws IOException {
		HuffmanTreeNode deep = leaf(255);
		for (int i = 0; i < 1000; i++) {
			deep = node(leaf(i % 256), deep);
		}
		HuffmanDecoder decoder = new HuffmanDecoder(deep);

		assertArrayEquals(new byte[] {(byte) 255},
				decoder.decode(bitStream("1".repeat(1000))));
	}
}
