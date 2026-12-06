package com.github.tareksaeed0.huffman.header;

import static com.github.tareksaeed0.TestSupport.bitsToBytes;
import static com.github.tareksaeed0.TestSupport.bytes;
import static com.github.tareksaeed0.TestSupport.leaf;
import static com.github.tareksaeed0.TestSupport.node;
import static com.github.tareksaeed0.TestSupport.sameShape;
import static com.github.tareksaeed0.TestSupport.toBits;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import com.github.tareksaeed0.huffman.tree.HuffmanTreeNode;
import com.github.tareksaeed0.io.BitInputStream;
import com.github.tareksaeed0.io.BitOutputStream;
import org.junit.jupiter.api.Test;

class HuffmanHeaderTest {
	private static HuffmanTreeNode sampleTree() {
		return node(leaf('a'), node(leaf('b'), leaf('c')));
	}

	private static byte[] write(HuffmanHeader header) throws IOException {
		ByteArrayOutputStream sink = new ByteArrayOutputStream();
		BitOutputStream outputStream = new BitOutputStream(sink);
		new HuffmanHeaderWriter(outputStream).write(header);
		outputStream.close();
		return sink.toByteArray();
	}

	private static HuffmanHeader read(byte[] bytes) throws IOException {
		return new HuffmanHeaderReader(
				new BitInputStream(new ByteArrayInputStream(bytes))).read();
	}

	private static byte[] rawHeader(long fileSize, int groupSize, byte... rest)
			throws IOException {
		ByteArrayOutputStream sink = new ByteArrayOutputStream();
		DataOutputStream data = new DataOutputStream(sink);
		data.writeLong(fileSize);
		data.writeInt(groupSize);
		data.write(rest);
		return sink.toByteArray();
	}

	@Test
	void headerExposesItsValues() {
		HuffmanTreeNode tree = sampleTree();

		HuffmanHeader header = new HuffmanHeader(7, 1, tree);

		assertEquals(7, header.getFileSize());
		assertEquals(1, header.getByteGroupSize());
		assertSame(tree, header.getTree());
	}

	@Test
	void emptyFileHeaderHasNoTree() {
		HuffmanHeader header = new HuffmanHeader(0, 3, null);

		assertEquals(0, header.getFileSize());
		assertNull(header.getTree());
	}

	@Test
	void headerRejectsInvalidArguments() {
		assertThrows(IllegalArgumentException.class,
				() -> new HuffmanHeader(-1, 1, sampleTree()));
		assertThrows(IllegalArgumentException.class,
				() -> new HuffmanHeader(1, 0, sampleTree()));
		assertThrows(IllegalArgumentException.class,
				() -> new HuffmanHeader(1, -4, sampleTree()));
		assertThrows(IllegalArgumentException.class,
				() -> new HuffmanHeader(5, 1, null));
		assertThrows(IllegalArgumentException.class,
				() -> new HuffmanHeader(0, 1, sampleTree()));
	}

	@Test
	void writerAndReaderRejectNullStreams() {
		assertThrows(NullPointerException.class,
				() -> new HuffmanHeaderWriter(null));
		assertThrows(NullPointerException.class,
				() -> new HuffmanHeaderReader(null));
	}

	@Test
	void emptyFileHeaderIsTwelveBytes() throws IOException {
		byte[] written = write(new HuffmanHeader(0, 4, null));

		assertArrayEquals(rawHeader(0, 4), written);
		assertEquals(12, written.length);
	}

	@Test
	void writesTheDocumentedLayout() throws IOException {
		byte[] written = write(new HuffmanHeader(7, 1, sampleTree()));

		String treeBits =
				"0" + "1" + toBits('a') + "0" + "1" + toBits('b') + "1" + toBits('c');
		byte[] expectedTree = bitsToBytes(treeBits);
		ByteArrayOutputStream expected = new ByteArrayOutputStream();
		expected.write(rawHeader(7, 1));
		expected.write(expectedTree);

		assertArrayEquals(expected.toByteArray(), written);
	}

	@Test
	void singleLeafTreeIsJustOneFlagAndTheSymbol() throws IOException {
		byte[] written = write(new HuffmanHeader(10, 2, leaf(0xAB, 0xCD)));

		String treeBits = "1" + toBits(0xAB) + toBits(0xCD);
		ByteArrayOutputStream expected = new ByteArrayOutputStream();
		expected.write(rawHeader(10, 2));
		expected.write(bitsToBytes(treeBits));
		assertArrayEquals(expected.toByteArray(), written);
	}

	@Test
	void fileSizeAboveFourGigabytesSurvives() throws IOException {
		long huge = 5_000_000_000L;

		HuffmanHeader header =
				read(write(new HuffmanHeader(huge, 1, sampleTree())));

		assertEquals(huge, header.getFileSize());
	}

	@Test
	void roundTripsTheSampleTree() throws IOException {
		HuffmanHeader header = read(write(new HuffmanHeader(7, 1, sampleTree())));

		assertEquals(7, header.getFileSize());
		assertEquals(1, header.getByteGroupSize());
		assertTrue(sameShape(sampleTree(), header.getTree()));
	}

	@Test
	void roundTripsAnEmptyFileHeader() throws IOException {
		HuffmanHeader header = read(write(new HuffmanHeader(0, 5, null)));

		assertEquals(0, header.getFileSize());
		assertEquals(5, header.getByteGroupSize());
		assertNull(header.getTree());
	}

	@Test
	void roundTripsASingleLeafTree() throws IOException {
		HuffmanHeader header = read(write(new HuffmanHeader(99, 3, leaf(1, 2, 3))));

		assertTrue(sameShape(leaf(1, 2, 3), header.getTree()));
	}

	@Test
	void roundTripsSymbolsWithEveryByteValue() throws IOException {
		HuffmanTreeNode tree =
				node(leaf(0), node(leaf(255), node(leaf(128), leaf(127))));

		HuffmanHeader header = read(write(new HuffmanHeader(4, 1, tree)));

		assertTrue(sameShape(tree, header.getTree()));
	}

	@Test
	void roundTripsMultiByteSymbols() throws IOException {
		HuffmanTreeNode tree =
				node(node(leaf(1, 2, 3), leaf(4, 5, 6)), leaf(7, 8, 9));

		HuffmanHeader header = read(write(new HuffmanHeader(9, 3, tree)));

		assertTrue(sameShape(tree, header.getTree()));
	}

	@Test
	void roundTripsLeftAndRightLeaningChains() throws IOException {
		HuffmanTreeNode right = leaf(0);
		HuffmanTreeNode left = leaf(0);
		for (int i = 1; i < 200; i++) {
			right = node(leaf(i % 256), right);
			left = node(left, leaf(i % 256));
		}

		assertTrue(sameShape(right,
				read(write(new HuffmanHeader(1, 1, right))).getTree()));
		assertTrue(
				sameShape(left, read(write(new HuffmanHeader(1, 1, left))).getTree()));
	}

	@Test
	void veryDeepTreesDoNotOverflowTheStack() throws IOException {
		HuffmanTreeNode tree = leaf(0);
		for (int i = 0; i < 50_000; i++) {
			tree = node(leaf(i % 256), tree);
		}

		HuffmanHeader header = read(write(new HuffmanHeader(1, 1, tree)));

		assertTrue(sameShape(tree, header.getTree()));
	}

	@Test
	void treeEndingMidByteLeavesTheNextBitsReadable() throws IOException {
		ByteArrayOutputStream sink = new ByteArrayOutputStream();
		BitOutputStream outputStream = new BitOutputStream(sink);
		new HuffmanHeaderWriter(outputStream)
				.write(new HuffmanHeader(4, 1, sampleTree()));
		for (char c : "10110".toCharArray()) {
			outputStream.writeBit(c == '1');
		}
		outputStream.close();

		BitInputStream in =
				new BitInputStream(new ByteArrayInputStream(sink.toByteArray()));
		HuffmanHeader header = new HuffmanHeaderReader(in).read();

		assertTrue(sameShape(sampleTree(), header.getTree()));
		int[] expected = {1, 0, 1, 1, 0};
		for (int bit : expected) {
			assertEquals(bit, in.readBit());
		}
	}

	@Test
	void emptyInputIsAnEndOfFileError() {
		assertThrows(EOFException.class, () -> read(new byte[0]));
	}

	@Test
	void truncatedFileSizeIsAnEndOfFileError() {
		assertThrows(EOFException.class, () -> read(bytes(0, 0, 0, 0, 0, 0, 0)));
	}

	@Test
	void missingGroupSizeIsAnEndOfFileError() {
		assertThrows(EOFException.class,
				() -> read(bytes(0, 0, 0, 0, 0, 0, 0, 5, 0, 0)));
	}

	@Test
	void negativeFileSizeIsRejected() throws IOException {
		byte[] corrupt = rawHeader(-1, 1);

		assertThrows(IOException.class, () -> read(corrupt));
	}

	@Test
	void nonPositiveGroupSizeIsRejected() throws IOException {
		assertThrows(IOException.class, () -> read(rawHeader(5, 0)));
		assertThrows(IOException.class, () -> read(rawHeader(5, -2)));
		assertThrows(IOException.class, () -> read(rawHeader(0, 0)));
	}

	@Test
	void missingTreeIsAnEndOfFileError() throws IOException {
		assertThrows(EOFException.class, () -> read(rawHeader(5, 1)));
	}

	@Test
	void treeCutOffAfterAnInternalFlagIsAnEndOfFileError() throws IOException {
		assertThrows(EOFException.class, () -> read(rawHeader(5, 1, (byte) 0)));
	}

	@Test
	void treeCutOffBeforeTheSecondChildIsAnEndOfFileError() throws IOException {
		byte[] tree = bitsToBytes("0" + "1" + toBits('a'));

		assertThrows(EOFException.class, () -> read(rawHeader(5, 1, tree)));
	}

	@Test
	void symbolCutOffMidwayIsAnError() throws IOException {
		byte[] tree = bitsToBytes("1" + toBits('a'));

		assertThrows(IOException.class, () -> read(rawHeader(5, 2, tree)));
	}

	@Test
	void everyStrictPrefixOfAValidHeaderIsRejected() throws IOException {
		byte[] full = write(new HuffmanHeader(7, 2,
				node(leaf(1, 2), node(leaf(3, 4), leaf(5, 6)))));

		for (int length = 0; length < full.length; length++) {
			byte[] prefix = java.util.Arrays.copyOf(full, length);
			final int cut = length;
			assertThrows(IOException.class, () -> read(prefix),
					"prefix of length " + cut + " was accepted");
		}
	}
}
