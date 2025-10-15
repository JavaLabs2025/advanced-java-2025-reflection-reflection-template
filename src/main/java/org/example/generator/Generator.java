package org.example.generator;

import java.lang.reflect.*;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

@SuppressWarnings("unchecked")
public class Generator {
    private final Random rnd = ThreadLocalRandom.current();
    private final int defaultMaxDepth;

    public Generator() {
        this(3);
    }

    public Generator(int defaultMaxDepth) {
        this.defaultMaxDepth = Math.max(1, defaultMaxDepth);
    }

    public <T> T generateValueOfType(Class<T> clazz)
            throws ReflectiveOperationException {
        return generate(clazz, new HashMap<>(), defaultMaxDepth);
    }

    private boolean isWrapperOrString(Class<?> c) {
        return c == Boolean.class || c == Byte.class || c == Short.class || c == Integer.class
                || c == Long.class || c == Float.class || c == Double.class
                || c == Character.class || c == String.class;
    }

    private Object primitiveValue(Class<?> c) {
        if (c == boolean.class || c == Boolean.class) return rnd.nextBoolean();
        if (c == byte.class    || c == Byte.class)    return (byte) rnd.nextInt();
        if (c == short.class   || c == Short.class)   return (short) rnd.nextInt();
        if (c == int.class     || c == Integer.class) return rnd.nextInt(10_000);
        if (c == long.class    || c == Long.class)    return rnd.nextLong();
        if (c == float.class   || c == Float.class)   return rnd.nextFloat() * 1000f;
        if (c == double.class  || c == Double.class)  return rnd.nextDouble() * 1000d;
        if (c == char.class    || c == Character.class) return (char) ('a' + rnd.nextInt(26));
        if (c == String.class) return randomString(3 + rnd.nextInt(8));
        throw new IllegalArgumentException("Unsupported primitive: " + c);
    }

    private String randomString(int n) {
        var sb = new StringBuilder(n);
        for (int i = 0; i < n; i++) {
            int t = rnd.nextInt(3);
            if (t == 0) sb.append((char) ('a' + rnd.nextInt(26)));
            else if (t == 1) sb.append((char) ('A' + rnd.nextInt(26)));
            else sb.append((char) ('0' + rnd.nextInt(10)));
        }
        return sb.toString();
    }

    private <E extends Enum<E>> E randomEnum(Class<E> e) {
        E[] vals = e.getEnumConstants();
        if (vals == null || vals.length == 0) return null;
        return vals[rnd.nextInt(vals.length)];
    }

    private <T> T generate(Class<T> type, Map<Class<?>, Integer> depth, int depthBudget)
            throws ReflectiveOperationException {

        if (type.isPrimitive() || isWrapperOrString(type)) {
            return (T) primitiveValue(type);
        }
        if (type.isEnum()) {
            T[] vals = type.getEnumConstants();
            if (vals == null || vals.length == 0) return null;
            return vals[rnd.nextInt(vals.length)];
        }

        if (type.isArray()) {
            int size = rnd.nextInt(3);
            Class<?> comp = type.getComponentType();
            Object arr = Array.newInstance(comp, size);
            for (int i = 0; i < size; i++) {
                Array.set(arr, i, generate(comp, depth, depthBudget));
            }
            return (T) arr;
        }

        Generatable ann = type.getAnnotation(Generatable.class);
        if (type.isInterface() || Modifier.isAbstract(type.getModifiers())) {
            if (ann == null || ann.implementations().length == 0) {
                throw new IllegalArgumentException("Нельзя сгенерировать " + type.getName());
            }
            Class<?> impl = ann.implementations()[rnd.nextInt(ann.implementations().length)];
            return (T) generate(impl, depth, depthBudget);
        }

        if (ann == null) {
            throw new IllegalArgumentException("Класс " + type.getName() + " не помечен @Generatable");
        }

        int maxDepthForType = ann.maxDepth() > 0 ? ann.maxDepth() : depthBudget;
        int used = depth.getOrDefault(type, 0);
        if (used >= maxDepthForType) {
            return null;
        }
        depth.put(type, used + 1);

        List<Constructor<?>> ctors = new ArrayList<>(List.of(type.getDeclaredConstructors()));
        Collections.shuffle(ctors, rnd);

        for (Constructor<?> ctor : ctors) {
            ctor.setAccessible(true);
            try {
                Object[] args = resolveArgs(ctor.getGenericParameterTypes(), depth, maxDepthForType);
                return (T) ctor.newInstance(args);
            } catch (Exception ignored) {
            }
        }

        try {
            Constructor<T> noArg = type.getDeclaredConstructor();
            noArg.setAccessible(true);
            return noArg.newInstance();
        } catch (Exception e) {
            throw new IllegalStateException("Не удалось создать " + type.getName(), e);
        }
    }

    private Object[] resolveArgs(Type[] types, Map<Class<?>, Integer> depth, int depthBudget)
            throws ReflectiveOperationException {
        Object[] args = new Object[types.length];
        for (int i = 0; i < types.length; i++) {
            args[i] = generateForType(types[i], depth, depthBudget);
        }
        return args;
    }

    private Object generateForType(Type t, Map<Class<?>, Integer> depth, int depthBudget)
            throws ReflectiveOperationException {
        if (t instanceof Class<?> c) {
            if (Collection.class.isAssignableFrom(c)) {
                return instantiateCollectionClass(c);
            }
            if (Optional.class.isAssignableFrom(c)) {
                return Optional.empty();
            }
            return generate(c, depth, depthBudget);
        } else if (t instanceof ParameterizedType p) {
            Class<?> raw = (Class<?>) p.getRawType();

            if (Optional.class == raw) {
                Type arg = p.getActualTypeArguments()[0];
                boolean present = rnd.nextBoolean();
                return present ? Optional.ofNullable(generateForType(arg, depth, depthBudget)) : Optional.empty();
            }

            if (Collection.class.isAssignableFrom(raw)) {
                Collection<Object> coll = instantiateCollectionClass(raw);
                Type elType = p.getActualTypeArguments()[0];
                int size = rnd.nextInt(3); // 0..2
                for (int i = 0; i < size; i++) {
                    coll.add(generateForType(elType, depth, depthBudget));
                }
                return coll;
            }

            if (Map.class.isAssignableFrom(raw)) {
                Map<Object, Object> m = instantiateMapClass(raw);
                Type kt = p.getActualTypeArguments()[0];
                Type vt = p.getActualTypeArguments()[1];
                int size = rnd.nextInt(3);
                for (int i = 0; i < size; i++) {
                    Object k = generateForType(kt, depth, depthBudget);
                    Object v = generateForType(vt, depth, depthBudget);
                    m.put(k, v);
                }
                return m;
            }

            return generate((Class<?>) raw, depth, depthBudget);
        }

        return null;
    }

    @SuppressWarnings("unchecked")
    private Collection<Object> instantiateCollectionClass(Class<?> raw) {
        if (raw == List.class || raw == Collection.class) return new ArrayList<>();
        if (raw == Set.class) return new HashSet<>();
        if (Collection.class.isAssignableFrom(raw)) {
            try {
                Constructor<?> c = raw.getDeclaredConstructor();
                c.setAccessible(true);
                return (Collection<Object>) c.newInstance();
            } catch (Exception e) {
                return new ArrayList<>();
            }
        }
        return new ArrayList<>();
    }

    @SuppressWarnings("unchecked")
    private Map<Object, Object> instantiateMapClass(Class<?> raw) {
        if (raw == Map.class) return new LinkedHashMap<>();
        if (Map.class.isAssignableFrom(raw)) {
            try {
                Constructor<?> c = raw.getDeclaredConstructor();
                c.setAccessible(true);
                return (Map<Object, Object>) c.newInstance();
            } catch (Exception e) {
                return new LinkedHashMap<>();
            }
        }
        return new LinkedHashMap<>();
    }
}
