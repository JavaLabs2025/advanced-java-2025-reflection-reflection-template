package org.example.generator;

import java.io.File;
import java.lang.annotation.Annotation;
import java.net.URISyntaxException;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class PackageUtils {
    public static Optional<Class<?>> getAnnotatedClass(
            final Class<?> targetClass,
            final Class<? extends Annotation> annotation,
            final String packageName
    ) {
        if (targetClass.isInterface()) {
            return handleInterfaceCase(targetClass, annotation, packageName);
        } else {
            return handleClassCase(targetClass, annotation);
        }
    }

    private static Optional<Class<?>> handleInterfaceCase(
            final Class<?> interfaceClass,
            final Class<? extends Annotation> annotation,
            final String packageName
    ) {
        boolean isInterfaceAnnotated = interfaceClass.isAnnotationPresent(annotation);
        List<Class<?>> implementations = findInterfaceImplementations(interfaceClass, packageName);

        if (implementations.isEmpty()) {
            System.out.printf("No implementations found for interface: %s%n",
                    interfaceClass.getCanonicalName());
            return Optional.empty();
        }

        Class<?> chosenImplementation = implementations.get(new Random().nextInt(implementations.size()));
        System.out.printf("Interface: %s, chosen implementation: %s%n",
                interfaceClass.getCanonicalName(), chosenImplementation.getCanonicalName());

        return isInterfaceAnnotated ?
                Optional.of(chosenImplementation) :
                getAnnotatedClass(chosenImplementation, annotation, packageName);
    }

    private static Optional<Class<?>> handleClassCase(
            final Class<?> clazz,
            final Class<? extends Annotation> annotation
    ) {
        return traverseClassHierarchy(clazz, annotation);
    }

    private static Optional<Class<?>> traverseClassHierarchy(
            Class<?> currentClass,
            final Class<? extends Annotation> annotation
    ) {
        while (currentClass != null && !currentClass.equals(Object.class)) {
            if (isClassOrInterfacesAnnotated(currentClass, annotation)) {
                return Optional.of(currentClass);
            }
            currentClass = currentClass.getSuperclass();
        }
        return Optional.empty();
    }

    private static boolean isClassOrInterfacesAnnotated(
            final Class<?> clazz,
            final Class<? extends Annotation> annotation
    ) {
        return clazz.isAnnotationPresent(annotation) ||
                Arrays.stream(clazz.getInterfaces())
                        .anyMatch(iface -> iface.isAnnotationPresent(annotation));
    }

    public static List<Class<?>> findInterfaceImplementations(Class<?> interfaceClass, String packageName) {
        return getPackageClasses(packageName)
                .filter(clazz ->  interfaceClass.isAssignableFrom(clazz) && !clazz.isInterface())
                .collect(Collectors.toList());
    }

    private static Stream<Class<?>> getPackageClasses(String packageName) {
        try {
            return getClassFiles(packageName)
                    .stream()
                    .map(file -> convertFileToClass(file, packageName))
                    .filter(Optional::isPresent)
                    .map(Optional::get);
        } catch (URISyntaxException e) {
            System.err.printf("Invalid package URI: %s%n", e.getMessage());
            return Stream.empty();
        }
    }

    private static List<File> getClassFiles(String packageName) throws URISyntaxException {
        String path = packageName.replace('.', '/');
        ClassLoader classLoader = Thread.currentThread().getContextClassLoader();
        var resource = classLoader.getResource(path);

        if (resource == null) {
            System.err.printf("Package not found: %s%n", packageName);
            return Collections.emptyList();
        }

        File directory = new File(resource.toURI());
        File[] files = directory.listFiles();

        if (files == null) {
            System.err.printf("No files found in package: %s%n", packageName);
            return Collections.emptyList();
        }

        return Arrays.stream(files)
                .filter(file -> file.getName().endsWith(".class"))
                .collect(Collectors.toList());
    }

    private static Optional<Class<?>> convertFileToClass(File classFile, String packageName) {
        String className = packageName + "." + classFile.getName().replace(".class", "");;

        try {
            return Optional.of(Class.forName(className));
        } catch (ClassNotFoundException e) {
            System.err.printf("Class not found: %s - %s%n", className, e.getMessage());
            return Optional.empty();
        } catch (NoClassDefFoundError e) {
            System.err.printf("Class definition not found: %s - %s%n", className, e.getMessage());
            return Optional.empty();
        }
    }
}
