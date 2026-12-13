package com.github.tareksaeed0.huffman;

import static com.github.tareksaeed0.TestSupport.ascii;
import static com.github.tareksaeed0.TestSupport.bytes;
import static com.github.tareksaeed0.TestSupport.compress;
import static com.github.tareksaeed0.TestSupport.decompress;
import static com.github.tareksaeed0.TestSupport.randomBytes;
import static com.github.tareksaeed0.TestSupport.roundTrip;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Random;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class HuffmanRoundTripTest {
	private static void assertRoundTrips(byte[] data, int groupSize)
			throws IOException {
		assertArrayEquals(data, roundTrip(data, groupSize),
				"length " + data.length + ", n = " + groupSize);
	}

	@ParameterizedTest
	@ValueSource(ints = {1, 2, 3, 4, 5, 8, 64, 1000})
	void emptyInput(int groupSize) throws IOException {
		assertRoundTrips(new byte[0], groupSize);
	}

	@ParameterizedTest
	@ValueSource(ints = {1, 2, 3, 4, 5, 8, 64})
	void singleByte(int groupSize) throws IOException {
		assertRoundTrips(bytes(0), groupSize);
		assertRoundTrips(bytes(1), groupSize);
		assertRoundTrips(bytes(255), groupSize);
	}

	@ParameterizedTest
	@ValueSource(ints = {1, 2, 3, 4, 5, 7})
	void everyLengthAroundGroupBoundaries(int groupSize) throws IOException {
		Random random = new Random(groupSize);

		for (int length = 0; length <= 6 * groupSize + 3; length++) {
			assertRoundTrips(randomBytes(random, length, 3), groupSize);
			assertRoundTrips(randomBytes(random, length, 256), groupSize);
		}
	}

	@ParameterizedTest
	@ValueSource(ints = {1, 2, 3, 4, 5})
	void identicalBytes(int groupSize) throws IOException {
		for (int length : new int[] {1, 2, 3, 4, 5, 6, 7, 100, 1001}) {
			byte[] data = new byte[length];
			Arrays.fill(data, (byte) 'q');
			assertRoundTrips(data, groupSize);
		}
	}

	@ParameterizedTest
	@ValueSource(ints = {1, 2, 3, 4, 5})
	void allZeroBytesDoNotConfuseThePaddingRule(int groupSize)
			throws IOException {
		for (int length = 1; length <= 25; length++) {
			assertRoundTrips(new byte[length], groupSize);
		}
	}

	@Test
	void trailingZeroBytesAreNotLostToPadding() throws IOException {
		assertRoundTrips(bytes('a', 'b', 'c', 0), 3);
		assertRoundTrips(bytes('a', 0), 4);
		assertRoundTrips(bytes('a', 0, 0), 2);
		assertRoundTrips(bytes('a', 'b', 0, 0, 0), 4);
	}

	@Test
	void partialLastGroupMatchingAFullGroupAfterPadding() throws IOException {
		assertRoundTrips(bytes('a', 0, 'a'), 2);
		assertRoundTrips(bytes('a', 'b', 0, 'a', 'b'), 3);
	}

	@ParameterizedTest
	@ValueSource(ints = {1, 2, 3, 4, 5})
	void everyByteValue(int groupSize) throws IOException {
		byte[] data = new byte[256];
		for (int i = 0; i < 256; i++) {
			data[i] = (byte) i;
		}
		assertRoundTrips(data, groupSize);

		byte[] repeated = new byte[256 * 7];
		for (int i = 0; i < repeated.length; i++) {
			repeated[i] = (byte) i;
		}
		assertRoundTrips(repeated, groupSize);
	}

	@ParameterizedTest
	@ValueSource(ints = {1, 2, 3, 4, 5})
	void textWithMultiByteCharacters(int groupSize) throws IOException {
		byte[] data =
				("Greedy algorithms: \u0627\u0644\u062E\u0648\u0627\u0631\u0632\u0645\u064A\u0627\u062A "
						+ "\u00E9\u00E8\u00FC \u2603 \uD83D\uDE00 Huffman codes!\n")
								.repeat(20).getBytes(StandardCharsets.UTF_8);

		assertRoundTrips(data, groupSize);
	}

	@ParameterizedTest
	@ValueSource(ints = {1, 2, 3, 4, 5})
	void windowsAndUnixLineEndingsAndControlBytes(int groupSize)
			throws IOException {
		assertRoundTrips(ascii("line1\r\nline2\nline3\r\n\t\0\u0001\u001A end"),
				groupSize);
	}

	@ParameterizedTest
	@ValueSource(ints = {1, 2, 3, 4, 5})
	void randomDataWithAVarietyOfAlphabetSizes(int groupSize) throws IOException {
		Random random = new Random(2024 + groupSize);

		for (int round = 0; round < 60; round++) {
			int alphabet = 1 + random.nextInt(256);
			byte[] data = randomBytes(random, random.nextInt(600), alphabet);
			assertRoundTrips(data, groupSize);
		}
	}

	@ParameterizedTest
	@ValueSource(ints = {1, 2, 3, 4, 5})
	void heavilySkewedFrequenciesGiveDeepTrees(int groupSize) throws IOException {
		ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
		int previous = 1, current = 1;
		for (int symbol = 0; symbol < 20; symbol++) {
			for (int i = 0; i < previous; i++) {
				for (int j = 0; j < groupSize; j++) {
					outputStream.write(symbol);
				}
			}
			int next = previous + current;
			previous = current;
			current = next;
		}

		assertRoundTrips(outputStream.toByteArray(), groupSize);
	}

	@ParameterizedTest
	@ValueSource(ints = {1, 2, 3, 4, 5})
	void largeSkewedInput(int groupSize) throws IOException {
		Random random = new Random(99);
		byte[] data = new byte[200_000];
		for (int i = 0; i < data.length; i++) {
			data[i] =
					(byte) (int) Math.min(255, Math.abs(random.nextGaussian()) * 12);
		}

		assertRoundTrips(data, groupSize);
	}

	@Test
	void dnaLikeSequence() throws IOException {
		Random random = new Random(4);
		byte[] letters = ascii("acgt");
		byte[] data = new byte[50_001];
		for (int i = 0; i < data.length; i++) {
			data[i] = letters[random.nextInt(4)];
		}

		for (int groupSize = 1; groupSize <= 5; groupSize++) {
			assertRoundTrips(data, groupSize);
		}
	}

	@ParameterizedTest
	@ValueSource(ints = {64, 100, 1000, 100_000})
	void veryLargeGroupSizes(int groupSize) throws IOException {
		assertRoundTrips(ascii("short input"), groupSize);
		assertRoundTrips(randomBytes(new Random(8), 500, 5), groupSize);
	}

	@ParameterizedTest
	@ValueSource(ints = {3, 4, 7, 8, 9})
	void manyDistinctSymbolsAcrossEveryTableImplementation(int groupSize)
			throws IOException {
		assertRoundTrips(randomBytes(new Random(31), 60_001, 256), groupSize);
	}

	@Test
	void decompressionNeedsNoKnowledgeOfTheGroupSize() throws IOException {
		byte[] data = randomBytes(new Random(6), 777, 20);

		for (int groupSize = 1; groupSize <= 5; groupSize++) {
			assertArrayEquals(data, decompress(compress(data, groupSize)));
		}
	}

	@Test
	void trailingBytesAfterTheCompressedDataAreIgnored() throws IOException {
		byte[] data = ascii("the quick brown fox");
		byte[] compressed = compress(data, 2);
		byte[] withGarbage = Arrays.copyOf(compressed, compressed.length + 10);
		Arrays.fill(withGarbage, compressed.length, withGarbage.length,
				(byte) 0xFF);

		assertArrayEquals(data, decompress(withGarbage));
	}

	@Test
	void compressedFileOfRepetitiveDataIsSmaller() throws IOException {
		byte[] data = ascii("abababababababababababab".repeat(100));

		assertTrue(compress(data, 1).length < data.length / 4);
		assertTrue(compress(data, 2).length < data.length / 4);
	}
}
