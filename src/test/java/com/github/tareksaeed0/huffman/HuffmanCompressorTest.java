package com.github.tareksaeed0.huffman;

import static com.github.tareksaeed0.TestSupport.ascii;
import static com.github.tareksaeed0.TestSupport.compress;
import static com.github.tareksaeed0.TestSupport.randomBytes;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.io.BufferedOutputStream;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class HuffmanCompressorTest {
	private static final int FIXED_HEADER_BYTES = 12;

	@ParameterizedTest
	@ValueSource(ints = {0, -1, -5})
	void nonPositiveGroupSizeIsRejected(int size) {
		assertThrows(IllegalArgumentException.class,
				() -> new HuffmanCompressor(size));
	}

	@Test
	void emptyInputProducesOnlyTheFixedHeader() throws IOException {
		byte[] compressed = compress(new byte[0], 3);

		assertEquals(FIXED_HEADER_BYTES, compressed.length);
		DataInputStream header =
				new DataInputStream(new ByteArrayInputStream(compressed));
		assertEquals(0L, header.readLong());
		assertEquals(3, header.readInt());
	}

	@Test
	void headerRecordsTheOriginalSizeAndGroupSize() throws IOException {
		byte[] compressed = compress(ascii("hello world"), 4);

		DataInputStream header =
				new DataInputStream(new ByteArrayInputStream(compressed));
		assertEquals(11L, header.readLong());
		assertEquals(4, header.readInt());
	}

	@Test
	void singleByteCostsTheHeaderPlusOneLeaf() throws IOException {
		assertEquals(14, compress(ascii("x"), 1).length);
	}

	@Test
	void aThousandIdenticalBytesCostTheSameAsOne() throws IOException {
		byte[] data = new byte[1000];
		Arrays.fill(data, (byte) 'z');

		assertEquals(14, compress(data, 1).length);
	}

	@Test
	void producesTheExpectedSizeForAHandComputedExample() throws IOException {
		assertEquals(FIXED_HEADER_BYTES + 5, compress(ascii("aaaabbc"), 1).length);
	}

	@Test
	void producesTheExpectedSizeForTheTextbookFrequencies() throws IOException {
		int[] counts = {5, 9, 12, 13, 16, 45};
		ByteArrayOutputStream data = new ByteArrayOutputStream();
		for (int symbol = 0; symbol < counts.length; symbol++) {
			for (int i = 0; i < counts[symbol]; i++) {
				data.write('a' + symbol);
			}
		}

		assertEquals(FIXED_HEADER_BYTES + 36,
				compress(data.toByteArray(), 1).length);
	}

	@Test
	void groupSizeLargerThanTheInputStillWorks() throws IOException {
		assertEquals(FIXED_HEADER_BYTES + 11, compress(ascii("abc"), 10).length);
	}

	@Test
	void repetitiveDataCompressesWell() throws IOException {
		byte[] data = new byte[100_000];
		Random random = new Random(1);
		for (int i = 0; i < data.length; i++) {
			data[i] = (byte) (random.nextInt(100) < 95 ? 'a' : 'b');
		}

		byte[] compressed = compress(data, 1);

		assertTrue(compressed.length < data.length / 7,
				"compressed size " + compressed.length);
	}

	@Test
	void uniformRandomDataGrowsOnlyByTheHeader() throws IOException {
		byte[] data = randomBytes(new Random(2), 4096, 256);

		byte[] compressed = compress(data, 1);

		assertTrue(compressed.length <= data.length + FIXED_HEADER_BYTES + 400,
				"compressed size " + compressed.length);
	}

	@Test
	void outputIsDeterministic() throws IOException {
		byte[] data = randomBytes(new Random(3), 2000, 30);

		assertArrayEquals(compress(data, 2), compress(data, 2));
	}

	@Test
	void readsTheSourceExactlyTwiceAndClosesEveryStream() throws IOException {
		byte[] data = ascii("abracadabra");
		AtomicInteger opened = new AtomicInteger();
		AtomicInteger closed = new AtomicInteger();

		new HuffmanCompressor(1).compress(() -> {
			opened.incrementAndGet();
			return new ByteArrayInputStream(data) {
				@Override
				public void close() throws IOException {
					closed.incrementAndGet();
					super.close();
				}
			};
		}, new ByteArrayOutputStream());

		assertEquals(2, opened.get());
		assertEquals(2, closed.get());
	}

	@Test
	void flushesTheOutputWithoutNeedingTheCallerToClose() throws IOException {
		byte[] data = ascii("some data to compress, some data");
		ByteArrayOutputStream sink = new ByteArrayOutputStream();
		OutputStream buffered = new BufferedOutputStream(sink, 1 << 16);

		new HuffmanCompressor(1).compress(() -> new ByteArrayInputStream(data),
				buffered);

		assertArrayEquals(compress(data, 1), sink.toByteArray());
	}

	@Test
	void detectsInputThatChangesBetweenPasses() {
		List<byte[]> versions = new ArrayList<>();
		versions.add(ascii("aaaa"));
		versions.add(ascii("aaab"));
		AtomicInteger call = new AtomicInteger();

		assertThrows(IOException.class, () -> new HuffmanCompressor(1).compress(
				() -> new ByteArrayInputStream(versions.get(call.getAndIncrement())),
				new ByteArrayOutputStream()));
	}

	@Test
	void propagatesFailuresOpeningTheInput() {
		assertThrows(IOException.class,
				() -> new HuffmanCompressor(1).compress(() -> {
					throw new IOException("no such file");
				}, new ByteArrayOutputStream()));
	}

	@Test
	void propagatesFailuresReadingTheInput() {
		InputStream failing = new InputStream() {
			@Override
			public int read() throws IOException {
				throw new IOException("read error");
			}
		};

		assertThrows(IOException.class, () -> new HuffmanCompressor(1)
				.compress(() -> failing, new ByteArrayOutputStream()));
	}

	@Test
	void propagatesFailuresWritingTheOutput() {
		OutputStream failing = new OutputStream() {
			@Override
			public void write(int b) throws IOException {
				throw new IOException("disk full");
			}
		};

		assertThrows(IOException.class, () -> new HuffmanCompressor(1)
				.compress(() -> new ByteArrayInputStream(ascii("abc")), failing));
	}
}
