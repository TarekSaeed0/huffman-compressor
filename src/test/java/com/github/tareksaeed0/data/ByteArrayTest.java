package com.github.tareksaeed0.data;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ByteArrayTest {
	@Test
	void equalContentMeansEqual() {
		ByteArray a = new ByteArray(new byte[] {1, 2, 3});
		ByteArray b = new ByteArray(new byte[] {1, 2, 3});

		assertEquals(a, b);
		assertEquals(a.hashCode(), b.hashCode());
	}

	@Test
	void differentContentOrLengthMeansNotEqual() {
		ByteArray base = new ByteArray(new byte[] {1, 2, 3});

		assertNotEquals(base, new ByteArray(new byte[] {1, 2, 4}));
		assertNotEquals(base, new ByteArray(new byte[] {1, 2}));
		assertNotEquals(base, new ByteArray(new byte[] {1, 2, 3, 0}));
		assertNotEquals(base, new ByteArray(new byte[] {3, 2, 1}));
	}

	@Test
	void emptyArraysAreEqual() {
		assertEquals(new ByteArray(new byte[0]), new ByteArray(new byte[0]));
		assertEquals(0, new ByteArray(new byte[0]).length());
	}

	@SuppressWarnings("unlikely-arg-type")
	@Test
	void equalsIsSafeForNullAndForeignTypes() {
		ByteArray a = new ByteArray(new byte[] {1});

		assertFalse(a.equals(null));
		assertFalse(a.equals("not a byte array"));
		assertFalse(a.equals(new byte[] {1}));
		assertTrue(a.equals(a));
	}

	@Test
	void worksAsHashMapKey() {
		Map<ByteArray, Integer> map = new HashMap<>();
		map.put(new ByteArray(new byte[] {1, 2}), 1);
		map.merge(new ByteArray(new byte[] {1, 2}), 1, Integer::sum);
		map.put(new ByteArray(new byte[] {2, 1}), 7);

		assertEquals(2, map.size());
		assertEquals(2, map.get(new ByteArray(new byte[] {1, 2})));
		assertEquals(7, map.get(new ByteArray(new byte[] {2, 1})));
	}

	@Test
	void negativeBytesAreComparedByValue() {
		ByteArray a = new ByteArray(new byte[] {(byte) 0xFF, (byte) 0x80});
		ByteArray b = new ByteArray(new byte[] {-1, -128});

		assertEquals(a, b);
	}

	@Test
	void exposesTheWrappedArrayAndLength() {
		byte[] raw = {9, 8, 7};
		ByteArray wrapped = new ByteArray(raw);

		assertSame(raw, wrapped.getBytes());
		assertEquals(3, wrapped.length());
	}
}
