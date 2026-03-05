package com.lms.loan.controller;

import org.junit.jupiter.api.TestInstance;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.mockito.Mockito;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.lang.annotation.Annotation;
import java.lang.reflect.Array;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@ExtendWith(MockitoExtension.class)
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ControllerLayerSmokeTest {

    Stream<Class<?>> controllerClasses() {
        return Stream.of(
                AdminRepaymentMonitoringController.class,
                ApplicationController.class,
                AuditController.class,
                AuthController.class,
                CoApplicantController.class,
                CollectionController.class,
                CustomerController.class,
                DashboardController.class,
                DisbursementController.class,
                DocumentController.class,
                EmiCalculatorController.class,
                FileUploadController.class,
                ForeclosureController.class,
                HealthController.class,
                KycController.class,
                LoanController.class,
                LoanFormApplicationController.class,
                NotificationController.class,
                PaymentController.class,
                PenaltyController.class,
                RepaymentScheduleController.class,
                SessionController.class,
                TransactionController.class,
                WebhookController.class,
                WorkflowController.class
        );
    }

    @ParameterizedTest(name = "{0} can be instantiated with mocked dependencies")
    @MethodSource("controllerClasses")
    void shouldInstantiateControllers(Class<?> controllerClass) throws Exception {
        Object instance = instantiateWithMocks(controllerClass);
        assertNotNull(instance);
    }

    @ParameterizedTest(name = "{0} endpoint annotations are present")
    @MethodSource("controllerClasses")
    void restControllersShouldExposeAtLeastOneMappedMethod(Class<?> controllerClass) {
        if (!controllerClass.isAnnotationPresent(RestController.class)) {
            return;
        }

        long mappedMethods = Arrays.stream(controllerClass.getDeclaredMethods())
                .filter(this::isMappedEndpoint)
                .count();

        assertTrue(mappedMethods > 0, () -> controllerClass.getSimpleName() + " has no mapped endpoint methods");
    }

    private Object instantiateWithMocks(Class<?> type) throws Exception {
        Constructor<?>[] constructors = type.getDeclaredConstructors();
        if (constructors.length == 0) {
            Constructor<?> ctor = type.getDeclaredConstructor();
            ctor.setAccessible(true);
            return ctor.newInstance();
        }

        Constructor<?> target = Arrays.stream(constructors)
                .max(Comparator.comparingInt(Constructor::getParameterCount))
                .orElseThrow();

        target.setAccessible(true);
        Object[] args = Arrays.stream(target.getParameterTypes())
                .map(this::valueForType)
                .toArray();

        Object instance = target.newInstance(args);
        injectFieldDependencies(instance);
        return instance;
    }

    private void injectFieldDependencies(Object instance) {
        Class<?> current = instance.getClass();
        while (current != null && current != Object.class) {
            for (Field field : current.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers())) {
                    continue;
                }

                try {
                    field.setAccessible(true);
                    if (!field.getType().isPrimitive() && field.get(instance) != null) {
                        continue;
                    }
                    Object value = valueForType(field.getType());
                    if (value != null || field.getType().isPrimitive()) {
                        field.set(instance, value);
                    }
                } catch (Exception ignored) {
                    // Final fields are usually satisfied via constructor injection.
                }
            }
            current = current.getSuperclass();
        }
    }

    private Object valueForType(Class<?> type) {
        if (type == String.class) {
            return "test";
        }
        if (type == boolean.class || type == Boolean.class) {
            return false;
        }
        if (type == int.class || type == Integer.class) {
            return 0;
        }
        if (type == long.class || type == Long.class) {
            return 0L;
        }
        if (type == double.class || type == Double.class) {
            return 0.0d;
        }
        if (type == float.class || type == Float.class) {
            return 0.0f;
        }
        if (type == short.class || type == Short.class) {
            return (short) 0;
        }
        if (type == byte.class || type == Byte.class) {
            return (byte) 0;
        }
        if (type == char.class || type == Character.class) {
            return '\0';
        }
        if (type.isEnum()) {
            Object[] constants = type.getEnumConstants();
            return constants != null && constants.length > 0 ? constants[0] : null;
        }
        if (type.isArray()) {
            return Array.newInstance(type.getComponentType(), 0);
        }
        if (type == List.class) {
            return Collections.emptyList();
        }
        if (type == Set.class) {
            return Collections.emptySet();
        }
        if (type == Map.class) {
            return Collections.emptyMap();
        }
        if (type == Optional.class) {
            return Optional.empty();
        }

        try {
            return Mockito.mock(type);
        } catch (RuntimeException ex) {
            return null;
        }
    }

    private boolean isMappedEndpoint(Method method) {
        for (Annotation annotation : method.getAnnotations()) {
            Class<? extends Annotation> annotationType = annotation.annotationType();
            if (annotationType == RequestMapping.class
                    || annotationType == GetMapping.class
                    || annotationType == PostMapping.class
                    || annotationType == PutMapping.class
                    || annotationType == DeleteMapping.class
                    || annotationType == PatchMapping.class) {
                return true;
            }
        }
        return false;
    }
}
