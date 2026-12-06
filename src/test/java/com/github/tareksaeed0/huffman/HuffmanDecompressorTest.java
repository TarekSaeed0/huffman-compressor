package com.github.tareksaeed0.huffman;

import static com.github.tareksaeed0.TestSupport.ascii;
import static com.github.tareksaeed0.TestSupport.bytes;
import static com.github.tareksaeed0.TestSupport.compress;
import static com.github.tareksaeed0.TestSupport.decompress;
import static com.github.tareksaeed0.TestSupport.leaf;
import static com.github.tareksaeed0.TestSupport.node;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import java.io.BufferedOutputStream;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.IOException;
import java.io.OutputStream;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicInteger;
import com.github.tareksaeed0.huffman.header.HuffmanHeader;
import com.github.tareksaeed0.huffman.header.HuffmanHeaderWriter;
import com.github.tareksaeed0.huffman.tree.HuffmanTreeNode;
import com.github.tareksaeed0.io.BitOutputStream;
import org.junit.jupiter.api.Test;

class HuffmanDecompressorTest {
	private static byte[] handmade(long fileSize, int groupSize,
			HuffmanTreeNode tree, String codeBits) throws IOException {
		ByteArrayOutputStream sink = new ByteArrayOutputStream();
		BitOutputStream outputStream = new BitOutputStream(sink);
		new HuffmanHeaderWriter(outputStream)
				.write(new HuffmanHeader(fileSize, groupSize, tree));
		for (char c : codeBits.toCharArray()) {
			outputStream.writeBit(c == '1');
		}
		outputStream.close();
		return sink.toByteArray();
	}

	@Test
	void decodesAHandmadeStream() throws IOException {
		HuffmanTreeNode tree = node(leaf('a'), node(leaf('b'), leaf('c')));

		byte[] compressed = handmade(5, 1, tree, "0" + "10" + "11" + "10" + "0");

		assertArrayEquals(ascii("abcba"), decompress(compressed));
	}

	@Test
	void singleSymbolFileNeedsNoCodeBitsAtAll() throws IOException {
		byte[] compressed = handmade(5, 1, leaf('x'), "");

		assertArrayEquals(ascii("xxxxx"), decompress(compressed));
	}

	@Test
	void finalGroupIsTruncatedToTheDeclaredFileSize() throws IOException {
		byte[] compressed = handmade(4, 3, leaf('x', 'y', 'z'), "");

		assertArrayEquals(ascii("xyzx"), decompress(compressed));
	}

	@Test
	void emptyFileDecompressesToNothing() throws IOException {
		assertEquals(0, decompress(compress(new byte[0], 4)).length);
	}

	@Test
	void emptyFileIgnoresAnythingAfterTheHeader() throws IOException {
		byte[] compressed = handmade(0, 2, null, "");
		byte[] padded = Arrays.copyOf(compressed, compressed.length + 5);

		assertEquals(0, decompress(padded).length);
	}

	@Test
	void emptyCompressedInputIsAnEndOfFileError() {
		assertThrows(EOFException.class, () -> decompress(new byte[0]));
	}

	@Test
	void headerSaysMoreDataThanTheFileHolds() throws IOException {
		HuffmanTreeNode tree = node(leaf('a'), leaf('b'));
		byte[] compressed = handmade(100, 1, tree, "010");

		assertThrows(EOFException.class, () -> decompress(compressed));
	}

	@Test
	void negativeSizeInHeaderIsRejected() throws IOException {
		ByteArrayOutputStream sink = new ByteArrayOutputStream();
		DataOutputStream data = new DataOutputStream(sink);
		data.writeLong(-5);
		data.writeInt(1);
		data.write(0xFF);

		assertThrows(IOException.class, () -> decompress(sink.toByteArray()));
	}

	@Test
	void everyStrictPrefixOfAValidFileIsRejected() throws IOException {
		byte[][] samples = {ascii("aaaabbc"), ascii("abracadabra"), ascii("x"),
				ascii("zzzzzzzz"), bytes(0, 1, 2, 3, 0, 1, 2, 3, 9)};

		for (byte[] sample : samples) {
			for (int groupSize = 1; groupSize <= 3; groupSize++) {
				byte[] full = compress(sample, groupSize);
				for (int length = 0; length < full.length; length++) {
					byte[] prefix = Arrays.copyOf(full, length);
					final String label = "sample size " + sample.length + ", n = "
							+ groupSize + ", prefix " + length + "/" + full.length;
					assertThrows(IOException.class, () -> decompress(prefix), label);
				}
			}
		}
	}

	@Test
	void closesTheInputAndFlushesTheOutput() throws IOException {
		byte[] compressed = compress(ascii("flush and close me"), 1);
		AtomicInteger closed = new AtomicInteger();
		ByteArrayOutputStream sink = new ByteArrayOutputStream();
		OutputStream buffered = new BufferedOutputStream(sink, 1 << 16);

		new HuffmanDecompressor()
				.decompress(() -> new ByteArrayInputStream(compressed) {
					@Override
					public void close() throws IOException {
						closed.incrementAndGet();
						super.close();
					}
				}, buffered);

		assertEquals(1, closed.get());
		assertArrayEquals(ascii("flush and close me"), sink.toByteArray());
	}

	@Test
	void closesTheInputEvenWhenDecodingFails() {
		AtomicInteger closed = new AtomicInteger();

		assertThrows(IOException.class, () -> new HuffmanDecompressor()
				.decompress(() -> new ByteArrayInputStream(bytes(1, 2, 3)) {
					@Override
					public void close() throws IOException {
						closed.incrementAndGet();
						super.close();
					}
				}, new ByteArrayOutputStream()));

		assertEquals(1, closed.get());
	}

	@Test
	void propagatesFailuresOpeningTheInput() {
		assertThrows(IOException.class,
				() -> new HuffmanDecompressor().decompress(() -> {
					throw new IOException("no such file");
				}, new ByteArrayOutputStream()));
	}

	@Test
	void propagatesFailuresWritingTheOutput() throws IOException {
		byte[] compressed = compress(ascii("some data"), 1);
		OutputStream failing = new OutputStream() {
			@Override
			public void write(int b) throws IOException {
				throw new IOException("disk full");
			}
		};

		assertThrows(IOException.class, () -> new HuffmanDecompressor()
				.decompress(() -> new ByteArrayInputStream(compressed), failing));
	}
}
