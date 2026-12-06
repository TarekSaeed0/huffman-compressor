package com.github.tareksaeed0.io;

import static com.github.tareksaeed0.TestSupport.bytes;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Random;
import org.junit.jupiter.api.Test;

class BitInputStreamTest {
	private static BitInputStream streamOf(int... values) {
		return new BitInputStream(new ByteArrayInputStream(bytes(values)));
	}

	@Test
	void nullStreamIsRejected() {
		assertThrows(NullPointerException.class, () -> new BitInputStream(null));
	}

	@Test
	void bitsAreReadMostSignificantFirst() throws IOException {
		BitInputStream inputStream = streamOf(0xB1);
		int[] expected = {1, 0, 1, 1, 0, 0, 0, 1};

		for (int bit : expected) {
			assertEquals(bit, inputStream.readBit());
		}
		assertEquals(-1, inputStream.readBit());
	}

	@Test
	void readBitOnEmptyStreamKeepsReturningEndOfStream() throws IOException {
		BitInputStream inputStream = streamOf();

		assertEquals(-1, inputStream.readBit());
		assertEquals(-1, inputStream.readBit());
	}

	@Test
	void bitsContinueAcrossByteBoundaries() throws IOException {
		BitInputStream inputStream = streamOf(0x01, 0x80);

		for (int i = 0; i < 7; i++) {
			assertEquals(0, inputStream.readBit());
		}
		assertEquals(1, inputStream.readBit());
		assertEquals(1, inputStream.readBit());
		assertEquals(0, inputStream.readBit());
	}

	@Test
	void alignedByteReadReturnsUnsignedValues() throws IOException {
		BitInputStream inputStream = streamOf(0xFF, 0x00, 0x80);

		assertEquals(255, inputStream.read());
		assertEquals(0, inputStream.read());
		assertEquals(128, inputStream.read());
		assertEquals(-1, inputStream.read());
	}

	@Test
	void unalignedByteReadCombinesTwoSourceBytes() throws IOException {
		BitInputStream inputStream = streamOf(0xFF, 0x00);

		assertEquals(1, inputStream.readBit());
		assertEquals(0xFE, inputStream.read());
		assertEquals(0, inputStream.readBit());
	}

	@Test
	void unalignedByteReadAtEndOfStreamReturnsMinusOne() throws IOException {
		BitInputStream inputStream = streamOf(0xFF);

		inputStream.readBit();

		assertEquals(-1, inputStream.read());
	}

	@Test
	void bulkReadAlignedReturnsAvailableBytes() throws IOException {
		BitInputStream inputStream = streamOf(1, 2, 3);
		byte[] buffer = new byte[5];

		int count = inputStream.read(buffer, 0, 5);

		assertEquals(3, count);
		assertArrayEquals(bytes(1, 2, 3, 0, 0), buffer);
		assertEquals(-1, inputStream.read(buffer, 0, 5));
	}

	@Test
	void bulkReadHonoursOffset() throws IOException {
		BitInputStream inputStream = streamOf(7, 8);
		byte[] buffer = new byte[4];

		assertEquals(2, inputStream.read(buffer, 1, 2));
		assertArrayEquals(bytes(0, 7, 8, 0), buffer);
	}

	@Test
	void zeroLengthBulkReadReturnsZero() throws IOException {
		BitInputStream inputStream = streamOf(1);

		assertEquals(0, inputStream.read(new byte[4], 0, 0));
		assertEquals(1, inputStream.read());
	}

	@Test
	void bulkReadRejectsBadRanges() {
		BitInputStream inputStream = streamOf(1, 2, 3);
		byte[] buffer = new byte[4];

		assertThrows(IndexOutOfBoundsException.class,
				() -> inputStream.read(buffer, -1, 1));
		assertThrows(IndexOutOfBoundsException.class,
				() -> inputStream.read(buffer, 3, 2));
		assertThrows(IndexOutOfBoundsException.class,
				() -> inputStream.read(buffer, 0, -1));
	}

	@Test
	void unalignedBulkReadShiftsEveryByte() throws IOException {
		BitInputStream inputStream = streamOf(0xFF, 0x0F, 0xF0);
		byte[] buffer = new byte[2];

		inputStream.readBit();
		int count = inputStream.read(buffer, 0, 2);

		assertEquals(2, count);
		assertArrayEquals(bytes(0xFE, 0x1F), buffer);
	}

	@Test
	void unalignedBulkReadStopsAtEndOfStream() throws IOException {
		BitInputStream inputStream = streamOf(0xFF, 0x0F);
		byte[] buffer = new byte[5];

		inputStream.readBit();

		assertEquals(1, inputStream.read(buffer, 0, 5));
		assertEquals(0xFE, buffer[0] & 0xFF);
		assertEquals(-1, inputStream.read(buffer, 0, 5));
	}

	@Test
	void readNBytesWorksWhenUnaligned() throws IOException {
		BitInputStream inputStream = streamOf(0xFF, 0x00, 0xFF);

		inputStream.readBit();

		assertArrayEquals(bytes(0xFE, 0x01), inputStream.readNBytes(2));
	}

	@Test
	void alignToByteDiscardsRemainingBits() throws IOException {
		BitInputStream inputStream = streamOf(0xF0, 0xAA);

		inputStream.readBit();
		inputStream.readBit();
		inputStream.alignToByte();

		assertEquals(0xAA, inputStream.read());
	}

	@Test
	void alignToByteOnBoundaryChangesNothing() throws IOException {
		BitInputStream inputStream = streamOf(0xF0, 0xAA);

		inputStream.alignToByte();

		assertEquals(0xF0, inputStream.read());
	}

	@Test
	void availableAndCloseDelegateToTheSource() throws IOException {
		boolean[] closed = {false};
		ByteArrayInputStream source = new ByteArrayInputStream(bytes(1, 2, 3)) {
			@Override
			public void close() throws IOException {
				closed[0] = true;
				super.close();
			}
		};
		BitInputStream inputStream = new BitInputStream(source);

		assertEquals(3, inputStream.available());
		inputStream.close();

		assertTrue(closed[0]);
	}

	@Test
	void roundTripsRandomMixedOperationsWithBitOutputStream() throws IOException {
		Random random = new Random(777);

		for (int round = 0; round < 200; round++) {
			int operations = random.nextInt(50);
			int[] kinds = new int[operations];
			int[] values = new int[operations];

			ByteArrayOutputStream target = new ByteArrayOutputStream();
			BitOutputStream outputStream = new BitOutputStream(target);
			for (int i = 0; i < operations; i++) {
				kinds[i] = random.nextInt(2);
				if (kinds[i] == 0) {
					values[i] = random.nextInt(2);
					outputStream.writeBit(values[i]);
				} else {
					values[i] = random.nextInt(256);
					outputStream.write(values[i]);
				}
			}
			outputStream.close();

			BitInputStream inputStream =
					new BitInputStream(new ByteArrayInputStream(target.toByteArray()));
			for (int i = 0; i < operations; i++) {
				int actual = kinds[i] == 0 ? inputStream.readBit() : inputStream.read();
				assertEquals(values[i], actual, "round " + round + " op " + i);
			}
		}
	}
}
