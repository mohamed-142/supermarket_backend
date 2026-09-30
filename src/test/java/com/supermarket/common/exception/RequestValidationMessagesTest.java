package com.supermarket.common.exception;

import jakarta.validation.Constraint;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.ClassPathScanningCandidateComponentProvider;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.lang.annotation.Annotation;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * GL guard: every validation rule on every request DTO must use a message key that exists in both the
 * English and the Arabic messages file, so no field error can reach a user untranslated.
 */
class RequestValidationMessagesTest {

    @Test
    void everyValidationRule_usesAMessageKeyTranslatedInBothLanguages() throws Exception {
        Properties english = load("messages.properties");
        Properties arabic = load("messages_ar.properties");
        List<Class<?>> requests = requestClasses();
        List<String> problems = new ArrayList<>();

        for (Class<?> request : requests) {
            for (Field field : request.getDeclaredFields()) {
                for (Annotation annotation : field.getAnnotations()) {
                    if (!annotation.annotationType().isAnnotationPresent(Constraint.class)) {
                        continue;
                    }
                    String where = request.getSimpleName() + "." + field.getName()
                            + " @" + annotation.annotationType().getSimpleName();
                    String message = (String) annotation.annotationType().getMethod("message").invoke(annotation);
                    if (!message.matches("\\{[\\w.]+}")) {
                        problems.add(where + " has a fixed text instead of a message key: " + message);
                        continue;
                    }
                    String key = message.substring(1, message.length() - 1);
                    if (!english.containsKey(key) || !arabic.containsKey(key)) {
                        problems.add(where + " uses a key missing from a messages file: " + key);
                    }
                }
            }
        }

        assertThat(requests).as("request DTOs found").hasSizeGreaterThan(10);
        assertThat(problems).isEmpty();
    }

    private static List<Class<?>> requestClasses() throws ClassNotFoundException {
        ClassPathScanningCandidateComponentProvider scanner = new ClassPathScanningCandidateComponentProvider(false);
        scanner.addIncludeFilter((reader, factory) -> reader.getClassMetadata().getClassName().contains(".dto.request."));
        List<Class<?>> classes = new ArrayList<>();
        for (BeanDefinition candidate : scanner.findCandidateComponents("com.supermarket")) {
            classes.add(Class.forName(candidate.getBeanClassName()));
        }
        return classes;
    }

    private static Properties load(String resource) throws IOException {
        Properties properties = new Properties();
        try (Reader reader = new InputStreamReader(
                Objects.requireNonNull(RequestValidationMessagesTest.class.getClassLoader().getResourceAsStream(resource)),
                StandardCharsets.UTF_8)) {
            properties.load(reader);
        }
        return properties;
    }
}
