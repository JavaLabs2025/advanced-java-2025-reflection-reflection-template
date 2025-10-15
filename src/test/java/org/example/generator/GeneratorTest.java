package org.example.generator;

import org.example.classes.BinaryTreeNode;
import org.example.classes.Cart;
import org.example.classes.Example;
import org.example.classes.Product;
import org.example.classes.Rectangle;
import org.example.classes.Shape;
import org.example.classes.Triangle;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

import java.time.Duration;
import java.util.EnumSet;
import java.util.IdentityHashMap;
import java.util.LinkedList;
import java.util.Queue;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class GeneratorTest {

    @Test
    void generateCartWithProducts() throws Exception {
        Generator gen = new Generator(3);
        Cart cart = gen.generateValueOfType(Cart.class);
        assertNotNull(cart);
        assertNotNull(cart.getItems(), "Cart.getItems() не должен быть null");
    }

    enum LocalE { A, B, C }

    @Test
    void generateEnum() throws Exception {
        Generator gen = new Generator(3);
        LocalE e = gen.generateValueOfType(LocalE.class);
        assertNotNull(e);
        assertTrue(EnumSet.allOf(LocalE.class).contains(e));
    }

    @Test
    void unannotatedInterfaceFails() {
        interface Unannotated {}
        Generator gen = new Generator(3);
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> gen.generateValueOfType(Unannotated.class));
        assertTrue(ex.getMessage().contains("Нельзя сгенерировать"));
    }

    static Stream<Class<?>> allTypes() {
        return Stream.of(
                Example.class,
                Product.class,
                Cart.class,
                Rectangle.class,
                Triangle.class,
                BinaryTreeNode.class,
                Shape.class
        );
    }

    @ParameterizedTest
    @MethodSource("allTypes")
    void generatesAllKnownTypes(Class<?> type) {
        Generator gen = new Generator(3);

        Object obj = assertTimeoutPreemptively(
                Duration.ofSeconds(1),
                () -> gen.generateValueOfType((Class) type)
        );

        assertNotNull(obj);

        if (type == Shape.class) {
            assertTrue(obj instanceof Rectangle || obj instanceof Triangle);
        }
    }
    @Test
    void generatesGraphWithoutHanging_BinaryTreeNode() {
        Generator gen = new Generator(new java.util.Random(42));
        BinaryTreeNode root = assertTimeoutPreemptively(
                Duration.ofSeconds(1),
                () -> gen.generateValueOfType(BinaryTreeNode.class)
        );
        assertNotNull(root);

        IdentityHashMap<BinaryTreeNode, Boolean> seen = new IdentityHashMap<>();
        Queue<BinaryTreeNode> q = new LinkedList<>();
        q.add(root);
        while (!q.isEmpty() && seen.size() < 10_000) {
            BinaryTreeNode n = q.poll();
            if (n == null || seen.put(n, Boolean.TRUE) != null) continue;
            q.add(n.getLeft());
            q.add(n.getRight());
        }
        assertTrue(seen.size() >= 1);
    }

    @Test
    void generatesGraphWithSharingForInterface() throws Exception {
        Generator gen = new Generator(new java.util.Random(123));
        Object s = gen.generateValueOfType(Shape.class);
        assertNotNull(s);
    }
}
