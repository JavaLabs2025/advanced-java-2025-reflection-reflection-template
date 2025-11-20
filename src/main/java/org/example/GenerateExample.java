package org.example;


import org.example.classes.*;
import org.example.generator.Generator;

import java.util.Random;

public class GenerateExample {
    public static void main(String[] args) {
        Random random = new Random(42);
        var gen = new Generator(random, 3);
        generateAndPrint(gen, Product.class);
        generateAndPrint(gen, Rectangle.class);
        generateAndPrint(gen, Triangle.class);
        generateAndPrint(gen, Shape.class);
        generateAndPrint(gen, Cart.class);
        generateAndPrint(gen, BinaryTreeNode.class);
    }

    private static void generateAndPrint(Generator generator, Class<?> clazz) {
        try {
            Object generated = generator.generateByType(clazz, "org.example.classes");
            System.out.println(generated);
        } catch (Throwable e) {
            throw new RuntimeException(e);
        }
    }
}