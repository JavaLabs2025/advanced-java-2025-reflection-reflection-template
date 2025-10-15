package org.example;

import org.example.classes.*;
import org.example.generator.Generator;

public class GenerateExample {
    public static void main(String[] args) {
        var gen = new Generator(3);
        try {
            System.out.println(gen.generateValueOfType(Example.class));

            Shape shape = gen.generateValueOfType(Shape.class);
            System.out.println("shape: " + shape.getClass().getSimpleName()
                    + " area=" + shape.getArea() + " per=" + shape.getPerimeter());

            Cart cart = gen.generateValueOfType(Cart.class);
            System.out.println("cart items: " + (cart.getItems() == null ? 0 : cart.getItems().size()));

            BinaryTreeNode root = gen.generateValueOfType(BinaryTreeNode.class);
            System.out.println("tree root data: " + (root == null ? null : root.getData()));

        } catch (Throwable e) {
            throw new RuntimeException(e);
        }
    }
}