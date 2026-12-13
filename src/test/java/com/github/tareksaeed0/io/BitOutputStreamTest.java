package com.github.tareksaeed0.io;

import static com.github.tareksaeed0.TestSupport.bitsToBytes;
import static com.github.tareksaeed0.TestSupport.bytes;
import static com.github.tareksaeed0.TestSupport.toBits;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Random;
import com.github.tareksaeed0.data.BitArray;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class BitOutputStreamTest {
	private final ByteArrayOutputStream sink = new ByteArrayOutputStream();
	private final BitOutputStream outputStream = new BitOutputStream(sink);

	@Test
	void nullStreamIsRejected() {
		assertThrows(NullPointerException.class, () -> new BitOutputStream(null));
	}

	@Test
	void eightBitsFormOneByteMostSignificantFirst() throws IOException {
		for (char c : "10110001".toCharArray()) {
			outputStream.writeBit(c == '1');
		}
		outputStream.flush();

		assertArrayEquals(bytes(0xB1), sink.toByteArray());
	}

	@Test
	void partialByteIsHeldBackUntilAligned() throws IOException {
		outputStream.writeBit(1);
		outputStream.writeBit(0);
		outputStream.writeBit(1);

		assertEquals(0, sink.size());

		outputStream.alignToByte();

		assertArrayEquals(bytes(0b10100000), sink.toByteArray());
	}

	@Test
	void flushDoesNotEmitPartialBits() throws IOException {
		outputStream.writeBit(1);
		outputStream.flush();

		assertEquals(0, sink.size());
	}

	@Test
	void alignOnByteBoundaryAddsNothing() throws IOException {
		outputStream.alignToByte();
		assertEquals(0, sink.size());

		for (int i = 0; i < 8; i++) {
			outputStream.writeBit(1);
		}
		outputStream.alignToByte();
		outputStream.alignToByte();

		assertArrayEquals(bytes(0xFF), sink.toByteArray());
	}

	@Test
	void writingAfterAlignStartsAFreshByte() throws IOException {
		outputStream.writeBit(1);
		outputStream.alignToByte();
		outputStream.writeBit(1);
		outputStream.alignToByte();

		assertArrayEquals(bytes(0x80, 0x80), sink.toByteArray());
	}

	@Test
	void integerBitsAreValidated() throws IOException {
		outputStream.writeBit(0);
		outputStream.writeBit(1);

		assertThrows(IllegalArgumentException.class, () -> outputStream.writeBit(2));
		assertThrows(IllegalArgumentException.class, () -> outputStream.writeBit(-1));
	}

	@Test
	void alignedByteWriteAppearsAfterFlush() throws IOException {
		outputStream.write(0xA5);
		outputStream.flush();

		assertArrayEquals(bytes(0xA5), sink.toByteArray());
	}

	@Test
	void unalignedByteWriteStraddlesTwoOutputBytes() throws IOException {
		outputStream.writeBit(1);
		outputStream.write(0xFF);
		outputStream.alignToByte();

		assertArrayEquals(bytes(0xFF, 0x80), sink.toByteArray());
	}

	@Test
	void byteWriteMasksToLowEightBits() throws IOException {
		outputStream.write(0x1FF);
		outputStream.write(-1);
		outputStream.write(0x100);
		outputStream.flush();

		assertArrayEquals(bytes(0xFF, 0xFF, 0x00), sink.toByteArray());
	}

	@Test
	void bulkWriteAlignedAndUnaligned() throws IOException {
		outputStream.write(bytes(1, 2, 3));
		outputStream.writeBit(1);
		outputStream.write(bytes(0xFF, 0x00));
		outputStream.alignToByte();

		assertArrayEquals(bytes(1, 2, 3, 0xFF, 0x80, 0x00), sink.toByteArray());
	}

	@Test
	void bulkWriteHonoursOffsetAndLength() throws IOException {
		outputStream.write(bytes(9, 8, 7, 6, 5), 1, 3);

		assertArrayEquals(bytes(8, 7, 6), sink.toByteArray());
	}

	@Test
	void zeroLengthBulkWriteWritesNothing() throws IOException {
		outputStream.writeBit(1);
		outputStream.write(bytes(1, 2), 1, 0);
		outputStream.alignToByte();

		assertArrayEquals(bytes(0x80), sink.toByteArray());
	}

	@Test
	void bulkWriteRejectsBadRanges() {
		byte[] data = new byte[4];

		assertThrows(IndexOutOfBoundsException.class,
				() -> outputStream.write(data, -1, 1));
		assertThrows(IndexOutOfBoundsException.class, () -> outputStream.write(data, 3, 2));
		assertThrows(IndexOutOfBoundsException.class,
				() -> outputStream.write(data, 0, -1));
		assertThrows(NullPointerException.class, () -> outputStream.write((byte[]) null, 0, 0));
	}

	@Test
	void closePadsFlushesAndClosesTheUnderlyingStream() throws IOException {
		boolean[] closed = {false};
		ByteArrayOutputStream inner = new ByteArrayOutputStream() {
			@Override
			public void close() throws IOException {
				closed[0] = true;
				super.close();
			}
		};
		BitOutputStream stream = new BitOutputStream(inner);

		stream.writeBit(1);
		stream.writeBit(1);
		stream.close();

		assertTrue(closed[0]);
		assertArrayEquals(bytes(0xC0), inner.toByteArray());
	}

	@Test
	void closingWithNothingWrittenWritesNothing() throws IOException {
		outputStream.close();

		assertEquals(0, sink.size());
	}

	@Test
	void closeStillClosesUnderlyingStreamWhenFlushFails() {
		boolean[] closed = {false};
		java.io.OutputStream failing = new java.io.OutputStream() {
			@Override
			public void write(int b) throws IOException {
				throw new IOException("disk full");
			}

			@Override
			public void close() {
				closed[0] = true;
			}
		};
		BitOutputStream stream = new BitOutputStream(failing);

		assertDoesNotThrowOnWriteBit(stream);
		assertThrows(IOException.class, stream::close);
		assertTrue(closed[0]);
	}

	private static void assertDoesNotThrowOnWriteBit(BitOutputStream stream) {
		try {
			stream.writeBit(1);
		} catch (IOException e) {
			throw new AssertionError(e);
		}
	}

	@ParameterizedTest
	@ValueSource(ints = {0, 1, 2, 3, 4, 5, 6, 7})
	void byteWriteIsCorrectAtEveryBitOffset(int offset) throws IOException {
		StringBuilder expected = new StringBuilder();
		for (int i = 0; i < offset; i++) {
			outputStream.writeBit(1);
			expected.append('1');
		}

		outputStream.write(0xA5);
		outputStream.write(0x3C);
		outputStream.writeBit(1);
		expected.append(toBits(0xA5)).append(toBits(0x3C)).append('1');
		outputStream.alignToByte();

		assertArrayEquals(bitsToBytes(expected.toString()), sink.toByteArray());
	}

	@Test
	void writeBitsUsesOnlyTheLowestBits() throws IOException {
		outputStream.writeBits(0xFFF5L, 4);
		outputStream.writeBits(0x0AL, 4);

		assertArrayEquals(bytes(), sink.toByteArray());

		outputStream.alignToByte();

		assertArrayEquals(bytes(0x5A), sink.toByteArray());
	}

	@Test
	void writeBitsRejectsCountsOutsideAWord() {
		assertThrows(IllegalArgumentException.class,
				() -> outputStream.writeBits(0L, -1));
		assertThrows(IllegalArgumentException.class,
				() -> outputStream.writeBits(0L, 65));
	}

	@Test
	void writingZeroBitsDoesNothing() throws IOException {
		outputStream.writeBits(-1L, 0);
		outputStream.writeBits(new long[0], 0);
		outputStream.alignToByte();

		assertEquals(0, sink.size());
	}

	@ParameterizedTest
	@ValueSource(ints = {0, 1, 7, 8, 31, 63})
	void fullWordIsCorrectAtAnyOffset(int offset) throws IOException {
		StringBuilder expected = new StringBuilder("1".repeat(offset));
		for (int i = 0; i < offset; i++) {
			outputStream.writeBit(1);
		}

		long word = 0x0123456789ABCDEFL;
		outputStream.writeBits(word, 64);
		outputStream.alignToByte();
		expected.append(lowBits(word, 64));

		assertArrayEquals(bitsToBytes(expected.toString()), sink.toByteArray());
	}

	@ParameterizedTest
	@ValueSource(ints = {1, 63, 64, 65, 128, 130, 200})
	void wordArraysAreReadFromTheMostSignificantBit(int bitCount)
			throws IOException {
		BitArray code = new BitArray();
		Random random = new Random(bitCount);
		for (int i = 0; i < bitCount; i++) {
			code.add(random.nextBoolean());
		}

		outputStream.writeBit(1);
		outputStream.writeBits(code.getWords(), code.size());
		outputStream.alignToByte();

		assertArrayEquals(bitsToBytes("1" + code), sink.toByteArray());
	}

	@Test
	void flushEmitsCompleteBytesAndKeepsTheRemainder() throws IOException {
		outputStream.writeBits(0xABCL, 12);
		outputStream.flush();

		assertArrayEquals(bytes(0xAB), sink.toByteArray());

		outputStream.writeBits(0xDL, 4);
		outputStream.flush();

		assertArrayEquals(bytes(0xAB, 0xCD), sink.toByteArray());
	}

	@Test
	void randomVariableWidthWritesMatchAReferenceModel() throws IOException {
		Random random = new Random(777);
		StringBuilder expected = new StringBuilder();

		for (int i = 0; i < 5000; i++) {
			long value = random.nextLong();
			int bitCount = random.nextInt(65);
			outputStream.writeBits(value, bitCount);
			expected.append(lowBits(value, bitCount));

			if (random.nextInt(20) == 0) {
				outputStream.flush();
			}
		}
		outputStream.alignToByte();

		assertArrayEquals(bitsToBytes(expected.toString()), sink.toByteArray());
	}

	private static String lowBits(long value, int bitCount) {
		StringBuilder bits = new StringBuilder();
		for (int i = bitCount - 1; i >= 0; i--) {
			bits.append((value >>> i) & 1);
		}
		return bits.toString();
	}

	@Test
	void randomMixedWritesMatchAReferenceModel() throws IOException {
		Random random = new Random(12345);

		for (int round = 0; round < 200; round++) {
			ByteArrayOutputStream target = new ByteArrayOutputStream();
			BitOutputStream stream = new BitOutputStream(target);
			StringBuilder expected = new StringBuilder();

			int operations = random.nextInt(60);
			for (int i = 0; i < operations; i++) {
				switch (random.nextInt(3)) {
					case 0 -> {
						int bit = random.nextInt(2);
						stream.writeBit(bit);
						expected.append(bit);
					}
					case 1 -> {
						int value = random.nextInt(256);
						stream.write(value);
						expected.append(toBits(value));
					}
					default -> {
						byte[] chunk = new byte[random.nextInt(5)];
						random.nextBytes(chunk);
						stream.write(chunk);
						for (byte b : chunk) {
							expected.append(toBits(b));
						}
					}
				}
			}
			stream.alignToByte();

			assertArrayEquals(bitsToBytes(expected.toString()),
					target.toByteArray(), "round " + round);
		}
	}
}
