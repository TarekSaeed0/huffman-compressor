package com.github.tareksaeed0.io;

import static com.github.tareksaeed0.TestSupport.ascii;
import static com.github.tareksaeed0.TestSupport.bytes;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ByteGroupReaderTest {
	private static ByteGroupReader readerOf(byte[] data, int byteGroupSize) {
		return new ByteGroupReader(new ByteArrayInputStream(data), byteGroupSize);
	}

	private static byte[] next(ByteGroupReader reader) throws IOException {
		byte[] group = reader.read();
		return group == null ? null : group.clone();
	}

	@ParameterizedTest
	@ValueSource(ints = {0, -1, -100})
	void nonPositiveGroupSizeIsRejected(int size) {
		assertThrows(IllegalArgumentException.class,
				() -> new ByteGroupReader(new ByteArrayInputStream(new byte[0]), size));
	}

	@Test
	void nullStreamIsRejected() {
		assertThrows(NullPointerException.class,
				() -> new ByteGroupReader(null, 2));
	}

	@Test
	void emptyInputYieldsNothing() throws IOException {
		assertNull(readerOf(new byte[0], 3).read());
	}

	@Test
	void exactMultipleYieldsFullGroupsThenNull() throws IOException {
		ByteGroupReader reader = readerOf(bytes(1, 2, 3, 4, 5, 6), 3);

		assertArrayEquals(bytes(1, 2, 3), next(reader));
		assertArrayEquals(bytes(4, 5, 6), next(reader));
		assertNull(reader.read());
	}

	@Test
	void finalPartialGroupIsPaddedWithZeros() throws IOException {
		ByteGroupReader reader = readerOf(bytes(1, 2, 3, 4), 3);

		assertArrayEquals(bytes(1, 2, 3), next(reader));
		assertArrayEquals(bytes(4, 0, 0), next(reader));
		assertNull(reader.read());
	}

	@Test
	void paddingDoesNotLeakBytesFromThePreviousGroup() throws IOException {
		ByteGroupReader reader = readerOf(ascii("abcde"), 3);

		reader.read();

		assertArrayEquals(bytes('d', 'e', 0), next(reader));
	}

	@Test
	void groupSizeOneReturnsEveryByte() throws IOException {
		ByteGroupReader reader = readerOf(bytes(9, 0, 255), 1);

		assertArrayEquals(bytes(9), next(reader));
		assertArrayEquals(bytes(0), next(reader));
		assertArrayEquals(bytes(255), next(reader));
		assertNull(reader.read());
	}

	@Test
	void groupLargerThanInputYieldsOnePaddedGroup() throws IOException {
		ByteGroupReader reader = readerOf(bytes(1, 2), 5);

		assertArrayEquals(bytes(1, 2, 0, 0, 0), next(reader));
		assertNull(reader.read());
	}

	@Test
	void keepsReturningNullAfterTheEnd() throws IOException {
		ByteGroupReader reader = readerOf(bytes(1), 1);

		reader.read();

		assertNull(reader.read());
		assertNull(reader.read());
	}

	@Test
	void sourceThatReturnsOneByteAtATimeStillFillsGroups() throws IOException {
		byte[] data = bytes(1, 2, 3, 4, 5);

		InputStream trickle = new InputStream() {
			private int position = 0;

			@Override
			public int read() {
				return position < data.length ? data[position++] & 0xFF : -1;
			}

			@Override
			public int read(byte[] bytes, int offset, int length) {
				if (length == 0) {
					return 0;
				}

				int value = read();
				if (value < 0) {
					return -1;
				}

				bytes[offset] = (byte) value;

				return 1;
			}
		};

		ByteGroupReader reader = new ByteGroupReader(trickle, 2);

		assertArrayEquals(bytes(1, 2), next(reader));
		assertArrayEquals(bytes(3, 4), next(reader));
		assertArrayEquals(bytes(5, 0), next(reader));
		assertNull(reader.read());
	}

	@Test
	void ioErrorsFromTheSourceArePropagated() {
		InputStream failing = new InputStream() {
			@Override
			public int read() throws IOException {
				throw new IOException("boom");
			}
		};

		assertThrows(IOException.class,
				() -> new ByteGroupReader(failing, 2).read());
	}
}
