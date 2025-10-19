
import org.example.classes.*;
import org.example.generator.Generator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.DisplayName;

import java.lang.reflect.Field;

import static org.junit.jupiter.api.Assertions.*;

class GeneratorTest {

    private final Generator generator = new Generator();

    @Test
    @DisplayName("Генерация класса Example")
    void whenGenerateExample_thenSuccess() throws Exception {
        Object result = generator.generateValueOfType(Example.class);

        Example example = (Example) result;
        Field i = example.getClass().getDeclaredField("i");
        i.setAccessible(true);

        assertNotNull(result);
        assertInstanceOf(Example.class, result);
        assertTrue((int) i.get(example) >= 0 && (int) i.get(example) < 1000);
    }

    @Test
    @DisplayName("Генерация класса Product")
    void whenGenerateProduct_thenSuccess() throws Exception {
        Object result = generator.generateValueOfType(Product.class);

        Product product = (Product) result;

        assertNotNull(result);
        assertInstanceOf(Product.class, result);
        assertNotNull(product.getName());
        assertFalse(product.getName().isEmpty());
        assertTrue(product.getPrice() >= 0 && product.getPrice() <= 1000);
    }

    @Test
    @DisplayName("Генерация класса Rectangle")
    void whenGenerateRectangle_thenSuccess() throws Exception {
        Object result = generator.generateValueOfType(Rectangle.class);


        Rectangle rectangle = (Rectangle) result;
        double area = rectangle.getArea();
        double perimeter = rectangle.getPerimeter();

        assertNotNull(result);
        assertInstanceOf(Rectangle.class, result);
        assertTrue(area >= 0);
        assertTrue(perimeter >= 0);
    }

    @Test
    @DisplayName("Генерация класса Triangle")
    void whenGenerateTriangle_thenSuccess() throws Exception {
        Object result = generator.generateValueOfType(Triangle.class);

        Triangle triangle = (Triangle) result;
        double perimeter = triangle.getPerimeter();

        assertNotNull(result);
        assertInstanceOf(Triangle.class, result);
        assertTrue(perimeter >= 0);
    }

    @Test
    @DisplayName("Генерация BinaryTreeNode с ограниченной глубиной")
    void whenGenerateBinaryTreeNode_thenSuccess() throws Exception {
        Object result = generator.generateValueOfType(BinaryTreeNode.class);

        assertNotNull(result);
        assertInstanceOf(BinaryTreeNode.class, result);

        BinaryTreeNode node = (BinaryTreeNode) result;
        assertNotNull(node.getData());
        assertTrue(node.getData() >= 0 && node.getData() < 1000);

        if (node.getLeft() != null) {
            assertInstanceOf(BinaryTreeNode.class, node.getLeft());
            assertNull(node.getLeft().getLeft());
            assertNull(node.getLeft().getRight());
        }

        if (node.getRight() != null) {
            assertInstanceOf(BinaryTreeNode.class, node.getRight());
            assertNull(node.getRight().getLeft());
            assertNull(node.getRight().getRight());
        }
    }

    @Test
    @DisplayName("Генерация Cart с List<Product>")
    void whenGenerateCart_thenSuccess() throws Exception {
        Object result = generator.generateValueOfType(Cart.class);

        Cart cart = (Cart) result;

        assertNotNull(result);
        assertInstanceOf(Cart.class, result);
        assertNotNull(cart.getItems());
        assertFalse(cart.getItems().isEmpty());
        assertTrue(cart.getItems().size() >= 1 && cart.getItems().size() <= 3);

        for (Product product : cart.getItems()) {
            assertInstanceOf(Product.class, product);
            assertNotNull(product.getName());
            assertTrue(product.getPrice() >= 0);
        }
    }

    @Test
    @DisplayName("Генерация интерфейса Shape")
    void whenGenerateShape_thenSuccess() throws Exception {
        Object result = generator.generateValueOfType(Shape.class);

        Shape shape = (Shape) result;
        double perimeter = shape.getPerimeter();

        assertNotNull(result);
        assertInstanceOf(Shape.class, result);
        assertTrue(perimeter >= 0);
        assertTrue(shape instanceof Rectangle || shape instanceof Triangle);
    }

    @Test
    @DisplayName("Тестирование множественной генерации для разнообразия результатов")
    void multipleGenerationGivesDifferentResults() throws Exception {
        Product product1 = (Product) generator.generateValueOfType(Product.class);
        Product product2 = (Product) generator.generateValueOfType(Product.class);

        assertNotEquals(product1.getName(), product2.getName());
        assertNotEquals(product1.getPrice(), product2.getPrice());
    }

    @Test
    @DisplayName("Генерация Shape с разными реализациями")
    void shapeGeneratesDifferentImplementations() throws Exception {
        boolean foundRectangle = false;
        boolean foundTriangle = false;

        for (int i = 0; i < 10; i++) {
            Shape shape = (Shape) generator.generateValueOfType(Shape.class);
            if (shape instanceof Rectangle) foundRectangle = true;
            if (shape instanceof Triangle) foundTriangle = true;
            if (foundRectangle && foundTriangle) break;
        }

        assertTrue(foundRectangle, "Должен генерироваться Rectangle");
        assertTrue(foundTriangle, "Должен генерироваться Triangle");
    }
}