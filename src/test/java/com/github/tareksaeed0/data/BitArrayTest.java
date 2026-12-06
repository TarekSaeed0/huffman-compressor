package com.github.tareksaeed0.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class BitArrayTest {
	@Test
	void newArrayIsEmpty() {
		BitArray bits = new BitArray();

		assertEquals(0, bits.size());
		assertEquals("", bits.toString());
	}

	@Test
	void negativeCapacityIsRejected() {
		assertThrows(IllegalArgumentException.class, () -> new BitArray(-1));
	}

	@ParameterizedTest
	@ValueSource(ints = {0, 1, 63, 64, 65, 128, 1000})
	void initialCapacityDoesNotAffectSizeOrBehaviour(int capacity) {
		BitArray bits = new BitArray(capacity);
		assertEquals(0, bits.size());

		for (int i = 0; i < 300; i++) {
			bits.add(i % 3 == 0);
		}

		assertEquals(300, bits.size());
		for (int i = 0; i < 300; i++) {
			assertEquals(i % 3 == 0, bits.get(i), "bit " + i);
		}
	}

	@Test
	void addAppendsInOrderAndReturnsSameInstance() {
		BitArray bits = new BitArray();

		BitArray result = bits.add(true).add(false).add(true);

		assertSame(bits, result);
		assertEquals("101", bits.toString());
	}

	@Test
	void addAcceptsIntegerBits() {
		BitArray bits = new BitArray().add(1).add(0).add(1).add(1);

		assertEquals("1011", bits.toString());
	}

	@ParameterizedTest
	@ValueSource(ints = {2, -1, 255})
	void addRejectsNonBinaryIntegers(int value) {
		BitArray bits = new BitArray();

		assertThrows(IllegalArgumentException.class, () -> bits.add(value));
		assertEquals(0, bits.size());
	}

	@ParameterizedTest
	@ValueSource(ints = {1, 63, 64, 65, 127, 128, 129, 1000})
	void handlesSizesAroundWordBoundaries(int size) {
		BitArray bits = new BitArray();
		for (int i = 0; i < size; i++) {
			bits.add(i % 2 == 1);
		}

		assertEquals(size, bits.size());
		for (int i = 0; i < size; i++) {
			assertEquals(i % 2 == 1, bits.get(i), "bit " + i);
		}
	}

	@Test
	void allOnesAndAllZerosAreStoredFaithfully() {
		BitArray ones = new BitArray();
		BitArray zeros = new BitArray();
		for (int i = 0; i < 200; i++) {
			ones.add(true);
			zeros.add(false);
		}

		for (int i = 0; i < 200; i++) {
			assertTrue(ones.get(i));
			assertFalse(zeros.get(i));
		}
	}

	@Test
	void getOutOfBoundsThrows() {
		BitArray bits = new BitArray().add(true).add(false);

		assertThrows(IndexOutOfBoundsException.class, () -> bits.get(-1));
		assertThrows(IndexOutOfBoundsException.class, () -> bits.get(2));
		assertThrows(IndexOutOfBoundsException.class, () -> new BitArray().get(0));
	}

	@Test
	void getDoesNotExposeCapacityBeyondSize() {
		BitArray bits = new BitArray().add(true).add(true).add(true);

		assertThrows(IndexOutOfBoundsException.class, () -> bits.get(3));
	}

	@Test
	void setChangesOnlyTheTargetBit() {
		BitArray bits = new BitArray();
		for (int i = 0; i < 70; i++) {
			bits.add(false);
		}

		bits.set(0, true);
		bits.set(63, true);
		bits.set(64, true);
		bits.set(69, true);

		for (int i = 0; i < 70; i++) {
			boolean expected = i == 0 || i == 63 || i == 64 || i == 69;
			assertEquals(expected, bits.get(i), "bit " + i);
		}

		bits.set(63, false);
		assertFalse(bits.get(63));
		assertTrue(bits.get(64));
	}

	@Test
	void setAcceptsIntegerBitsAndRejectsOthers() {
		BitArray bits = new BitArray().add(false).add(false);

		bits.set(1, 1);
		assertEquals("01", bits.toString());
		bits.set(1, 0);
		assertEquals("00", bits.toString());
		assertThrows(IllegalArgumentException.class, () -> bits.set(0, 2));
		assertThrows(IllegalArgumentException.class, () -> bits.set(0, -1));
	}

	@Test
	void setOutOfBoundsThrows() {
		BitArray bits = new BitArray().add(true);

		assertThrows(IndexOutOfBoundsException.class, () -> bits.set(1, true));
		assertThrows(IndexOutOfBoundsException.class, () -> bits.set(-1, true));
	}

	@Test
	void cloneIsIndependentOfTheOriginal() {
		BitArray original = new BitArray().add(true).add(false);

		BitArray copy = original.clone();
		copy.add(true);
		copy.set(0, false);

		assertEquals("10", original.toString());
		assertEquals("001", copy.toString());
	}

	@Test
	void appendingToOriginalDoesNotAffectClone() {
		BitArray original = new BitArray().add(true);
		BitArray copy = original.clone();

		for (int i = 0; i < 100; i++) {
			original.add(false);
		}

		assertEquals("1", copy.toString());
	}

	@Test
	void cloneOfEmptyArrayWorks() {
		BitArray copy = new BitArray().clone();

		assertEquals(0, copy.size());
		assertEquals("1", copy.add(true).toString());
	}

	@Test
	void cloneThenAddLeavesPrefixUntouched() {
		BitArray parent = new BitArray().add(true).add(false);

		BitArray left = parent.clone().add(false);
		BitArray right = parent.clone().add(true);

		assertEquals("10", parent.toString());
		assertEquals("100", left.toString());
		assertEquals("101", right.toString());
	}

	@Test
	void toStringHandlesMoreThanOneWord() {
		BitArray bits = new BitArray();
		StringBuilder expected = new StringBuilder();

		for (int i = 0; i < 130; i++) {
			boolean bit = i % 5 == 0;
			bits.add(bit);
			expected.append(bit ? '1' : '0');
		}

		assertEquals(expected.toString(), bits.toString());
	}
}
