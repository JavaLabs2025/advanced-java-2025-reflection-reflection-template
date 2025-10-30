package org.example.generator;

import java.lang.reflect.*;
import java.util.*;
import java.util.concurrent.ThreadLocalRandom;

@SuppressWarnings("unchecked")
public class Generator {
    private final Random rnd;

    private static final int P_NULL = 10;
    private static final int P_REUSE = 50;

    public Generator() {
        this(ThreadLocalRandom.current());
    }

    public Generator(int ignoredDepth) {
        this(ThreadLocalRandom.current());
    }

    public Generator(Random rnd) {
        this.rnd = Objects.requireNonNull(rnd);
    }

    public <T> T generateValueOfType(Class<T> clazz) throws ReflectiveOperationException {
        State st = new State(rnd);
        return (T) generateGraphForClass(clazz, st);
    }

    private static final class State {
        final Random rnd;
        final ArrayList<Object> pool = new ArrayList<>();
        State(Random rnd) { this.rnd = rnd; }
    }

    private Object generateGraphForClass(Class<?> type, State st) throws ReflectiveOperationException {
        if (type.isPrimitive() || isWrapperOrString(type)) return primitiveValue(type);
        if (type.isEnum()) return pickEnumValue((Class<? extends Enum<?>>) type);
        if (type.isArray()) return randomArray(type.getComponentType(), st);
        if (Optional.class == type) return Optional.empty(); // сырая Optional без параметра

        Class<?> concrete = resolveConcrete(type);

        if (Collection.class.isAssignableFrom(concrete)) {
            return instantiateCollectionClass(concrete);
        }
        if (Map.class.isAssignableFrom(concrete)) {
            return instantiateMapClass(concrete);
        }

        Object shell = instantiateShell(concrete);
        st.pool.add(shell);

        populateFields(shell, st);
        return shell;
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

    private Object pickEnumValue(Class<? extends Enum<?>> e) {
        Object[] vals = e.getEnumConstants();
        if (vals == null || vals.length == 0) return null;
        return vals[rnd.nextInt(vals.length)];
    }

    private Object randomArray(Class<?> component, State st) throws ReflectiveOperationException {
        int size = rnd.nextInt(3); // 0..2
        Object arr = Array.newInstance(component, size);
        for (int i = 0; i < size; i++) {
            Object v = generateReferenceLike(component, null, st);
            Array.set(arr, i, v);
        }
        return arr;
    }

    private Class<?> resolveConcrete(Class<?> type) {
        if (!type.isInterface() && !Modifier.isAbstract(type.getModifiers())) {
            return type;
        }
        Generatable ann = type.getAnnotation(Generatable.class);
        if (ann == null || ann.implementations().length == 0) {
            throw new IllegalArgumentException("Нельзя сгенерировать " + type.getName());
        }
        Class<?>[] impls = ann.implementations();
        return impls[rnd.nextInt(impls.length)];
    }

    private Object instantiateShell(Class<?> type) throws ReflectiveOperationException {
        if (!type.isInterface() && !Modifier.isAbstract(type.getModifiers())) {
            Generatable ann = type.getAnnotation(Generatable.class);
            if (ann == null && !type.getName().startsWith("java.")) {
                throw new IllegalArgumentException("Класс " + type.getName() + " не помечен @Generatable");
            }
        }

        // Берём конструкторы в случайном порядке
        Constructor<?>[] ctors = type.getDeclaredConstructors();
        List<Constructor<?>> shuffled = new ArrayList<>(Arrays.asList(ctors));
        Collections.shuffle(shuffled, rnd);

        for (Constructor<?> ctor : shuffled) {
            try {
                ctor.setAccessible(true);
                Class<?>[] ptypes = ctor.getParameterTypes();
                Object[] args = new Object[ptypes.length];
                for (int i = 0; i < ptypes.length; i++) {
                    Class<?> p = ptypes[i];
                    if (p.isPrimitive() || isWrapperOrString(p) || p.isEnum()) {
                        args[i] = primitiveValue(p);
                    } else if (p.isArray()) {
                        // оболочка: пустой массив
                        args[i] = Array.newInstance(p.getComponentType(), 0);
                    } else if (Optional.class.isAssignableFrom(p)) {
                        args[i] = Optional.empty();
                    } else if (Collection.class.isAssignableFrom(p)) {
                        args[i] = instantiateCollectionClass(p);
                    } else if (Map.class.isAssignableFrom(p)) {
                        args[i] = instantiateMapClass(p);
                    } else {
                        args[i] = null;
                    }
                }
                return ctor.newInstance(args);
            } catch (Throwable ignore) {
                // пробуем следующий случайный конструктор
            }
        }

        Constructor<?> noArg = type.getDeclaredConstructor();
        noArg.setAccessible(true);
        return noArg.newInstance();
    }

    private void populateFields(Object obj, State st) throws ReflectiveOperationException {
        Class<?> c = obj.getClass();
        for (Field f : allFields(c)) {
            if (Modifier.isStatic(f.getModifiers())) continue;
            if (Modifier.isFinal(f.getModifiers())) continue;
            f.setAccessible(true);

            Object cur = f.get(obj);
            Class<?> ft = f.getType();
            Type gft = f.getGenericType();

            if (cur != null) {
                if (cur instanceof Collection<?> col) {
                    maybeFillCollection((Collection<Object>) col, gft, st, obj);
                } else if (cur instanceof Map<?, ?> map) {
                    maybeFillMap((Map<Object, Object>) map, gft, st, obj);
                }
                continue;
            }

            Object val = generateForField(ft, gft, st, obj);
            if (val != null || !ft.isPrimitive()) {
                f.set(obj, val);
            } else {
                f.set(obj, primitiveValue(ft));
            }
        }
    }

    private List<Field> allFields(Class<?> c) {
        ArrayList<Field> res = new ArrayList<>();
        for (Class<?> k = c; k != null && k != Object.class; k = k.getSuperclass()) {
            res.addAll(Arrays.asList(k.getDeclaredFields()));
        }
        return res;
    }

    private Object generateForField(Class<?> ft, Type gft, State st, Object owner) throws ReflectiveOperationException {
        if (ft.isPrimitive() || isWrapperOrString(ft)) return primitiveValue(ft);
        if (ft.isEnum()) return pickEnumValue((Class<? extends Enum<?>>) ft);

        if (ft.isArray()) {
            int n = rnd.nextInt(3);
            Object arr = Array.newInstance(ft.getComponentType(), n);
            for (int i = 0; i < n; i++) {
                Array.set(arr, i, generateReferenceLike(ft.getComponentType(), owner, st));
            }
            return arr;
        }

        if (Optional.class.isAssignableFrom(ft)) {
            Type arg = (gft instanceof ParameterizedType pt) ? pt.getActualTypeArguments()[0] : Object.class;
            boolean present = rnd.nextBoolean();
            if (!present) return Optional.empty();
            Object elem = generateForTypeToken(arg, st, owner);
            return Optional.ofNullable(elem);
        }

        if (Collection.class.isAssignableFrom(ft)) {
            Collection<Object> c = instantiateCollectionClass(ft);
            maybeFillCollection(c, gft, st, owner);
            return c;
        }

        if (Map.class.isAssignableFrom(ft)) {
            Map<Object, Object> m = instantiateMapClass(ft);
            maybeFillMap(m, gft, st, owner);
            return m;
        }

        return generateReferenceLike(ft, owner, st);
    }

    private Object generateForTypeToken(Type t, State st, Object owner) throws ReflectiveOperationException {
        if (t instanceof Class<?> c) {
            return generateForField(c, c, st, owner);
        } else if (t instanceof ParameterizedType pt) {
            Class<?> raw = (Class<?>) pt.getRawType();
            return generateForField(raw, pt, st, owner);
        } else {
            return null;
        }
    }

    private void maybeFillCollection(Collection<Object> c, Type gft, State st, Object owner) throws ReflectiveOperationException {
        Type elemType = (gft instanceof ParameterizedType pt) ? pt.getActualTypeArguments()[0] : Object.class;
        int add = rnd.nextInt(3); // 0..2
        for (int i = 0; i < add; i++) {
            c.add(generateForTypeToken(elemType, st, owner));
        }
    }

    private void maybeFillMap(Map<Object, Object> m, Type gft, State st, Object owner) throws ReflectiveOperationException {
        Type kt = Object.class, vt = Object.class;
        if (gft instanceof ParameterizedType pt) {
            kt = pt.getActualTypeArguments()[0];
            vt = pt.getActualTypeArguments()[1];
        }
        int add = rnd.nextInt(3);
        for (int i = 0; i < add; i++) {
            Object k = generateForTypeToken(kt, st, owner);
            Object v = generateForTypeToken(vt, st, owner);
            m.put(k, v);
        }
    }

    private Object generateReferenceLike(Class<?> ft, Object owner, State st) throws ReflectiveOperationException {
        if (!ft.isPrimitive() && rnd.nextInt(100) < P_NULL) return null;

        ArrayList<Object> candidates = new ArrayList<>();
        for (Object o : st.pool) {
            if (o != owner && ft.isInstance(o)) candidates.add(o);
        }
        if (!candidates.isEmpty() && rnd.nextInt(100) < P_REUSE) {
            return candidates.get(rnd.nextInt(candidates.size()));
        }

        Class<?> concrete = resolveConcrete(ft);
        if (concrete.isPrimitive() || isWrapperOrString(concrete) || concrete.isEnum() || concrete.isArray()) {
            return generateGraphForClass(concrete, st);
        }
        if (Collection.class.isAssignableFrom(concrete)) {
            return instantiateCollectionClass(concrete);
        }
        if (Map.class.isAssignableFrom(concrete)) {
            return instantiateMapClass(concrete);
        }

        Object shell = instantiateShell(concrete);
        st.pool.add(shell);
        populateFields(shell, st);
        return shell;
    }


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
