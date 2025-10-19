package org.example;

import org.example.classes.*;
import org.example.generator.Generator;

public class GenerateExample {
    public static void main(String[] args) {
        var gen = new Generator();

        try {
            System.out.println("=== Testing Generator ===");

            System.out.println("\n1. Generating Example:");
            Object example = gen.generateValueOfType(Example.class);
            System.out.println(example);

            System.out.println("\n2. Generating Product:");
            Object product = gen.generateValueOfType(Product.class);
            System.out.println(product);

            System.out.println("\n3. Generating Rectangle:");
            Object rectangle = gen.generateValueOfType(Rectangle.class);
            System.out.println(rectangle);

            System.out.println("\n4. Generating Triangle:");
            Object triangle = gen.generateValueOfType(Triangle.class);
            System.out.println(triangle);

            System.out.println("\n5. Generating BinaryTreeNode:");
            Object node = gen.generateValueOfType(BinaryTreeNode.class);
            System.out.println(node);

            System.out.println("\n6. Generating Cart:");
            Object cart = gen.generateValueOfType(Cart.class);
            System.out.println(cart);

            System.out.println("\n7. Generating Shape (interface):");
            Object shape = gen.generateValueOfType(Shape.class);
            System.out.println(shape);

        } catch (Throwable e) {
            e.printStackTrace();
        }
    }
}