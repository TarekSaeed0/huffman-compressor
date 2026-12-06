package com.github.tareksaeed0.io;

import static com.github.tareksaeed0.TestSupport.bytes;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import org.junit.jupiter.api.Test;

class ByteCountingInputStreamTest {
	private static ByteCountingInputStream countingOver(int length) {
		return new ByteCountingInputStream(
				new ByteArrayInputStream(new byte[length]));
	}

	@Test
	void nullStreamIsRejected() {
		assertThrows(NullPointerException.class,
				() -> new ByteCountingInputStream(null));
	}

	@Test
	void startsAtZero() {
		assertEquals(0, countingOver(10).getByteCount());
	}

	@Test
	void countsSingleByteReads() throws IOException {
		ByteCountingInputStream inputStream = countingOver(3);

		inputStream.read();
		inputStream.read();

		assertEquals(2, inputStream.getByteCount());
	}

	@Test
	void endOfStreamIsNotCounted() throws IOException {
		ByteCountingInputStream inputStream = countingOver(1);

		inputStream.read();
		assertEquals(-1, inputStream.read());
		assertEquals(-1, inputStream.read(new byte[4], 0, 4));

		assertEquals(1, inputStream.getByteCount());
	}

	@Test
	void countsBulkReadsByBytesActuallyRead() throws IOException {
		ByteCountingInputStream inputStream = countingOver(10);

		assertEquals(4, inputStream.read(new byte[4]));
		assertEquals(6, inputStream.read(new byte[100], 0, 100));

		assertEquals(10, inputStream.getByteCount());
	}

	@Test
	void zeroLengthReadDoesNotCount() throws IOException {
		ByteCountingInputStream inputStream = countingOver(5);

		assertEquals(0, inputStream.read(new byte[4], 0, 0));

		assertEquals(0, inputStream.getByteCount());
	}

	@Test
	void countsPartialReadsFromTrickleSources() throws IOException {
		InputStream trickle = new InputStream() {
			private int remaining = 5;

			@Override
			public int read() {
				return remaining-- > 0 ? 1 : -1;
			}

			@Override
			public int read(byte[] b, int off, int len) {
				int value = read();
				if (value < 0) {
					return -1;
				}
				b[off] = (byte) value;
				return 1;
			}
		};
		ByteCountingInputStream inputStream = new ByteCountingInputStream(trickle);

		assertEquals(5, inputStream.readAllBytes().length);
		assertEquals(5, inputStream.getByteCount());
	}

	@Test
	void readNBytesIsCounted() throws IOException {
		ByteCountingInputStream inputStream = countingOver(8);

		inputStream.readNBytes(3);

		assertEquals(3, inputStream.getByteCount());
	}

	@Test
	void skippedBytesAreCounted() throws IOException {
		ByteCountingInputStream inputStream = countingOver(10);

		assertEquals(4, inputStream.skip(4));
		assertEquals(10, inputStream.skip(100) + 4);

		assertEquals(10, inputStream.getByteCount());
	}

	@Test
	void negativeSkipDoesNotChangeTheCount() throws IOException {
		ByteCountingInputStream inputStream = countingOver(10);

		inputStream.skip(-5);

		assertEquals(0, inputStream.getByteCount());
	}

	@Test
	void emptySourceCountsZero() throws IOException {
		ByteCountingInputStream inputStream = countingOver(0);

		assertEquals(0, inputStream.readAllBytes().length);
		assertEquals(0, inputStream.getByteCount());
	}

	@Test
	void returnedDataIsUnchanged() throws IOException {
		ByteCountingInputStream inputStream =
				new ByteCountingInputStream(new ByteArrayInputStream(bytes(5, 6, 7)));

		assertEquals(5, inputStream.read());
		assertEquals(6, inputStream.read());
		assertEquals(7, inputStream.read());
	}

	@Test
	void markAndResetAreNotSupported() throws IOException {
		ByteCountingInputStream inputStream = countingOver(3);

		assertFalse(inputStream.markSupported());
		inputStream.mark(10);
		assertThrows(IOException.class, inputStream::reset);
	}
}
