package org.example.generator;

import org.example.classes.*;

import java.lang.reflect.Constructor;
import java.util.*;


public class Generator {
    private final Random random = new Random();
    private int currentDepth = 0;
    private final int maxDepth = 1;

    public Object generateValueOfType(Class<?> clazz) throws Exception {
        if (!clazz.isAnnotationPresent(Generatable.class)) {
            throw new Exception("Class with name '" + clazz.getSimpleName() + "' does not have annotation @Generatable");
        }

        if (clazz.isInterface()) {
            return generateInterfaceImplementation(clazz);
        }

        if (clazz == BinaryTreeNode.class) {
            currentDepth++;
            if (currentDepth > maxDepth) {
                currentDepth--;
                return null;
            }
        }

        try {
            Constructor<?>[] constructors = clazz.getDeclaredConstructors();
            Constructor<?> constructor = constructors[0];

            Class<?>[] parameterTypes = constructor.getParameterTypes();
            Object[] parameters = new Object[parameterTypes.length];

            int i = 0;
            for (Class<?> parameterType : parameterTypes) {
                Object value = generateValueForField(parameterType);
                parameters[i++] = value;
                System.out.println("For field " + parameterType.getName() + " was generate random value: " + value);
            }

            return constructor.newInstance(parameters);
        } finally {
            if (clazz == BinaryTreeNode.class) {
                currentDepth--;
            }
        }
    }

    private Object generateInterfaceImplementation(Class<?> clazz) throws Exception {
        if (clazz == Shape.class) {
            if (random.nextBoolean()) {
                return generateValueOfType(Rectangle.class);
            } else {
                return generateValueOfType(Triangle.class);
            }
        }

        throw new Exception("Unsupported interface: " + clazz.getSimpleName());
    }

    private Object generateBinaryTreeNode() throws Exception {
        Integer data = random.nextInt(100);

        BinaryTreeNode left = null;
        BinaryTreeNode right = null;

        if (currentDepth <= maxDepth) {
            left = (BinaryTreeNode) generateValueOfType(BinaryTreeNode.class);
            right = (BinaryTreeNode) generateValueOfType(BinaryTreeNode.class);
        }

        return new BinaryTreeNode(data, left, right);
    }

    private Object generateValueForField(Class<?> clazz) throws Exception {
        if (clazz == BinaryTreeNode.class) {
            return generateBinaryTreeNode();
        }

        if (clazz == int.class || clazz == Integer.class) {
            return random.nextInt(1000);
        } else if (clazz == double.class || clazz == Double.class) {
            return random.nextDouble() * 1000;
        } else if (clazz == String.class) {
            return generateString();
        } else if (List.class.isAssignableFrom(clazz)) {
            return generateList();
        }

        throw new Exception("Unsupported class type");
    }

    private Object generateList() throws Exception {
        List<Object> list = new ArrayList<>();
        int size = random.nextInt(3) + 1;

        for (int i = 0; i < size; i++) {
            Object product = generateValueOfType(Product.class);
            list.add(product);
        }

        return list;
    }

    private Object generateString() {
        int length = random.nextInt(10) + 1;
        char[] characters = new char[length];
        for (int i = 0; i < length; i++) {
            characters[i] = (char) ('a' + random.nextInt(26));
        }

        return new String(characters);
    }
}