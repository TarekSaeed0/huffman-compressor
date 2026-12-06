package com.github.tareksaeed0;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import com.github.tareksaeed0.data.ByteArray;
import com.github.tareksaeed0.huffman.HuffmanCompressor;
import com.github.tareksaeed0.huffman.HuffmanDecompressor;
import com.github.tareksaeed0.huffman.tree.HuffmanTreeInternalNode;
import com.github.tareksaeed0.huffman.tree.HuffmanTreeLeafNode;
import com.github.tareksaeed0.huffman.tree.HuffmanTreeNode;
import com.github.tareksaeed0.io.BitInputStream;

public final class TestSupport {
	private TestSupport() {}

	public static byte[] bytes(int... values) {
		byte[] result = new byte[values.length];
		for (int i = 0; i < values.length; i++) {
			result[i] = (byte) values[i];
		}
		return result;
	}

	public static byte[] ascii(String text) {
		return text.getBytes(java.nio.charset.StandardCharsets.ISO_8859_1);
	}

	public static byte[] randomBytes(Random random, int length, int alphabet) {
		byte[] result = new byte[length];
		for (int i = 0; i < length; i++) {
			result[i] = (byte) random.nextInt(alphabet);
		}
		return result;
	}

	public static byte[] bitsToBytes(String bits) {
		byte[] result = new byte[(bits.length() + 7) / 8];
		for (int i = 0; i < bits.length(); i++) {
			if (bits.charAt(i) == '1') {
				result[i / 8] |= (byte) (0x80 >>> (i % 8));
			}
		}

		return result;
	}

	public static String toBits(int value) {
		String bits = Integer.toBinaryString(value & 0xFF);

		return "0".repeat(8 - bits.length()) + bits;
	}

	public static BitInputStream bitStream(String bits) {
		return new BitInputStream(new ByteArrayInputStream(bitsToBytes(bits)));
	}

	public static HuffmanTreeLeafNode leaf(int... symbol) {
		return new HuffmanTreeLeafNode(bytes(symbol));
	}

	public static HuffmanTreeInternalNode node(HuffmanTreeNode left,
			HuffmanTreeNode right) {
		return new HuffmanTreeInternalNode(left, right);
	}

	public static boolean sameShape(HuffmanTreeNode a, HuffmanTreeNode b) {
		Deque<HuffmanTreeNode[]> stack = new ArrayDeque<>();
		stack.push(new HuffmanTreeNode[] {a, b});

		while (!stack.isEmpty()) {
			HuffmanTreeNode[] pair = stack.pop();

			if (pair[0] instanceof HuffmanTreeLeafNode x
					&& pair[1] instanceof HuffmanTreeLeafNode y) {
				if (!Arrays.equals(x.getSymbol(), y.getSymbol())) {
					return false;
				}
			} else if (pair[0] instanceof HuffmanTreeInternalNode x
					&& pair[1] instanceof HuffmanTreeInternalNode y) {
				stack.push(new HuffmanTreeNode[] {x.getLeft(), y.getLeft()});
				stack.push(new HuffmanTreeNode[] {x.getRight(), y.getRight()});
			} else {
				return false;
			}
		}

		return true;
	}

	public static Map<ByteArray, Integer> leafDepths(HuffmanTreeNode tree) {
		Map<ByteArray, Integer> depths = new HashMap<>();
		Deque<HuffmanTreeNode> nodes = new ArrayDeque<>();
		Deque<Integer> levels = new ArrayDeque<>();
		nodes.push(tree);
		levels.push(0);
		while (!nodes.isEmpty()) {
			HuffmanTreeNode current = nodes.pop();
			int depth = levels.pop();
			if (current instanceof HuffmanTreeLeafNode leaf) {
				depths.put(new ByteArray(leaf.getSymbol()), depth);
			} else {
				HuffmanTreeInternalNode internal = (HuffmanTreeInternalNode) current;
				nodes.push(internal.getLeft());
				levels.push(depth + 1);
				nodes.push(internal.getRight());
				levels.push(depth + 1);
			}
		}
		return depths;
	}

	public static byte[] compress(byte[] data, int byteGroupSize)
			throws IOException {
		ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
		new HuffmanCompressor(byteGroupSize)
				.compress(() -> new ByteArrayInputStream(data), outputStream);
		return outputStream.toByteArray();
	}

	public static byte[] decompress(byte[] compressed) throws IOException {
		ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
		new HuffmanDecompressor()
				.decompress(() -> new ByteArrayInputStream(compressed), outputStream);
		return outputStream.toByteArray();
	}

	public static byte[] roundTrip(byte[] data, int byteGroupSize)
			throws IOException {
		return decompress(compress(data, byteGroupSize));
	}
}
