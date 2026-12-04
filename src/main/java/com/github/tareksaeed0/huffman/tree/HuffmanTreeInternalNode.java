package com.github.tareksaeed0.huffman.tree;

public final class HuffmanTreeInternalNode extends HuffmanTreeNode {
	private HuffmanTreeNode left = null, right = null;

	public HuffmanTreeInternalNode() {}

	public HuffmanTreeInternalNode(HuffmanTreeNode left, HuffmanTreeNode right) {
		this.left = left;
		this.right = right;
	}

	public HuffmanTreeNode getLeft() {
		return left;
	}

	public void setLeft(HuffmanTreeNode left) {
		this.left = left;
	}

	public HuffmanTreeNode getRight() {
		return right;
	}

	public void setRight(HuffmanTreeNode right) {
		this.right = right;
	}

}


