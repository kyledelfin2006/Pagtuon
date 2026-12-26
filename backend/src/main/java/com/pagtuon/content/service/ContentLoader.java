package com.pagtuon.content.service;

import com.pagtuon.content.domain.Lesson;
import com.pagtuon.content.domain.Scenario;
import com.pagtuon.content.exception.InvalidContentException;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;
import tools.jackson.core.JacksonException;
import tools.jackson.core.StreamReadFeature;
import tools.jackson.core.json.JsonFactory;
import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.MapperFeature;
import tools.jackson.databind.json.JsonMapper;

/** Reads the content folder and refuses to return anything unless all of it is valid. */
public class ContentLoader {

    static final String TRACK = "backend";

    /** Strict on purpose: a misspelt or repeated field is an error, not something to ignore. */
    private static final JsonMapper JSON = JsonMapper.builder(
                    JsonFactory.builder().enable(StreamReadFeature.STRICT_DUPLICATE_DETECTION).build())
            .enable(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES)
            .enable(DeserializationFeature.FAIL_ON_TRAILING_TOKENS)
            .disable(MapperFeature.ALLOW_COERCION_OF_SCALARS)
            .build();

    public ContentCatalog load(Path root) {
        List<String> problems = new ArrayList<>();
        Path lessonFolder = root.resolve(TRACK).resolve("lessons");
        Map<String, Lesson> lessons = readAll(lessonFolder, Lesson.class, problems);
        // File names start with a number (001-), so sorting them gives the order in which scenarios unlock.
        Map<String, Scenario> scenarios = readAll(root.resolve(TRACK).resolve("scenarios"), Scenario.class, problems);
        if (problems.isEmpty()) {
            problems.addAll(new ContentValidator().validate(lessonFolder, lessons, scenarios));
        }
        if (!problems.isEmpty()) {
            throw new InvalidContentException(problems);
        }

        Map<String, String> markdown = new HashMap<>();
        for (Lesson lesson : lessons.values()) {
            markdown.put(lesson.id(), readText(lessonFolder.resolve(lesson.body())));
        }
        return new ContentCatalog(List.copyOf(lessons.values()), markdown, List.copyOf(scenarios.values()));
    }

    private static <T> Map<String, T> readAll(Path folder, Class<T> type, List<String> problems) {
        Map<String, T> byFileName = new TreeMap<>();
        try (Stream<Path> files = Files.list(folder)) {
            for (Path file : files.filter(f -> f.getFileName().toString().endsWith(".json")).toList()) {
                String name = file.getFileName().toString();
                try {
                    T value = JSON.readValue(readText(file), type);
                    if (value == null) {
                        problems.add(name + ": the file is empty");
                    } else {
                        byFileName.put(name, value);
                    }
                } catch (JacksonException e) {
                    problems.add(name + ": " + e.getOriginalMessage() + at(e));
                }
            }
        } catch (IOException e) {
            problems.add(folder + ": the folder cannot be read");
        }
        return byFileName;
    }

    private static String at(JacksonException e) {
        return e.getLocation() == null ? "" : " (line " + e.getLocation().getLineNr() + ")";
    }

    private static String readText(Path file) {
        try {
            return Files.readString(file);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
