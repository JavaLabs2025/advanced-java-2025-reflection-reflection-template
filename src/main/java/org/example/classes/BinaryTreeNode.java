package org.example.classes;

import org.example.generator.Generatable;

@Generatable
public class BinaryTreeNode {
    private Integer data;
    private BinaryTreeNode left;
    private BinaryTreeNode right;

    public BinaryTreeNode(Integer data, BinaryTreeNode left, BinaryTreeNode right) {
        this.data = data;
        this.left = left;
        this.right = right;
    }

    public Integer getData() {
        return data;
    }

    public BinaryTreeNode getLeft() {
        return left;
    }

    public BinaryTreeNode getRight() {
        return right;
    }

    public void setLeft(BinaryTreeNode left) {
        this.left = left;
    }

    public void setRight(BinaryTreeNode right) {
        this.right = right;
    }

    @Override
    public String toString() {
        String leftString = "null";
        if (this.left != null) {
            leftString = this.left.toString();
        }
        String rightString = "null";
        if (this.right != null) {
            rightString = this.right.toString();
        }
        return "BinaryTreeNode(data: " + this.data +
                ", left: " + leftString +
                ", right: " + rightString +
                ")";
    }
}
