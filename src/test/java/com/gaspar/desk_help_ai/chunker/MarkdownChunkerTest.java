package com.gaspar.desk_help_ai.chunker;

import com.gaspar.desk_help_ai.chunker.dto.Chunk;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

class MarkdownChunkerTest {

    private final MarkdownChunker chunker = new MarkdownChunker();

    @Test
    void chunksIntroAndTwoSectionsInOrder() {
        String markdown = """
                # Título del doc

                Texto de la intro útil.

                ## Uno
                Contenido uno.

                ## Dos
                Contenido dos.
                """;

        List<Chunk> chunks = chunker.chunk("demo.md", markdown);

        assertEquals(3, chunks.size());
        assertEquals(List.of("Intro", "Uno", "Dos"),
                chunks.stream().map(Chunk::header).toList());

        Chunk intro = chunks.get(0);
        assertEquals("demo.md", intro.sourceFile());
        assertEquals("demo.md#Intro", intro.id());
        assertTrue(intro.text().contains("Texto de la intro útil."));

        Chunk uno = chunks.get(1);
        assertEquals("demo.md#Uno", uno.id());
        assertTrue(uno.text().contains("Contenido uno."));
        assertFalse(uno.text().contains("Contenido dos."));
    }

    @Test
    void keepsH3SubheadingsInsideParentH2Section() {
        String markdown = """
                ## Horarios de atención

                Todos en GMT-3.

                ### Comercial
                Lunes a viernes de 9 a 18.

                ### Soporte
                Sábados de 9 a 13.

                ## Ubicación
                Tandil.
                """;

        List<Chunk> chunks = chunker.chunk("company-info.md", markdown);

        assertEquals(2, chunks.size());
        assertEquals("Horarios de atención", chunks.get(0).header());
        assertTrue(chunks.get(0).text().contains("### Comercial"));
        assertTrue(chunks.get(0).text().contains("### Soporte"));
        assertTrue(chunks.get(0).text().contains("Sábados de 9 a 13."));
        assertEquals("Ubicación", chunks.get(1).header());
    }

    @Test
    void skipsEmptyAndWhitespaceOnlySections() {
        String markdown = "## Vacia\n\n   \n\t\n## Real\nTexto real.\n## AlFinalVacia\n   ";

        List<Chunk> chunks = chunker.chunk("test.md", markdown);

        assertEquals(1, chunks.size());
        assertEquals("Real", chunks.get(0).header());
        assertEquals("Real\n\nTexto real.", chunks.get(0).text());
    }

    @Test
    void doesNotEmitIntroWhenDocumentStartsWithH2() {
        String markdown = "## Primera\nContenido A\n## Segunda\nContenido B";

        List<Chunk> chunks = chunker.chunk("sin-intro.md", markdown);

        assertEquals(2, chunks.size());
        assertEquals("Primera", chunks.get(0).header());
        assertEquals("Segunda", chunks.get(1).header());
        assertFalse(chunks.stream().anyMatch(c -> c.header().equals("Intro")));
    }

    @Test
    void handlesBlankMarkdownWithoutChunks() {
        assertTrue(chunker.chunk("vacio.md", "").isEmpty());
        assertTrue(chunker.chunk("espacios.md", "  \n\n   \n").isEmpty());
        assertFalse(chunker.chunk("solo-h1.md", "# Solo título sin bajada\n").isEmpty());
    }

    @Test
    void generatesDistinctIdsAcrossFilesWithSameHeading() {
        List<Chunk> first = chunker.chunk("a.md", "## Envios\nTexto A");
        List<Chunk> second = chunker.chunk("b.md", "## Envios\nTexto B");

        assertEquals(1, first.size());
        assertEquals(1, second.size());
        assertNotEquals(first.get(0).id(), second.get(0).id());
        assertEquals("Envios", first.get(0).header());
        assertEquals("Envios", second.get(0).header());
    }

    @Test
    void chunksAllCorpusFilesWithExpectedCountsAndUniqueIds() throws IOException {
        Path corpusDir = Path.of("corpus");
        assertTrue(Files.isDirectory(corpusDir), "No se encontró la carpeta corpus/ en el working directory");

        List<Path> files;
        try (Stream<Path> paths = Files.list(corpusDir)) {
            files = paths.filter(p -> p.toString().endsWith(".md")).sorted().toList();
        }
        assertEquals(12, files.size(), "Se esperaban 12 archivos .md en corpus/");

        List<Chunk> allChunks = new ArrayList<>();
        for (Path file : files) {
            List<Chunk> fromFile = chunker.chunkFile(file);
            String raw = Files.readString(file, StandardCharsets.UTF_8);
            List<Chunk> fromString = chunker.chunk(file.getFileName().toString(), raw);
            assertEquals(fromString, fromFile, "chunkFile y chunk deben dar lo mismo para " + file);
            allChunks.addAll(fromFile);
        }

        assertEquals(63, allChunks.size(), "Se esperaban 51 secciones ## con cuerpo + 12 intros = 63 chunks");

        for (Chunk chunk : allChunks) {
            assertFalse(chunk.text().isBlank(), "Chunk con text vacío: " + chunk.id());
            assertNotNull(chunk.id());
            assertNotNull(chunk.sourceFile());
            assertFalse(chunk.sourceFile().contains("/"), "sourceFile debe ser nombre de archivo, no path completo");
        }

        Set<String> ids = new HashSet<>();
        for (Chunk chunk : allChunks) {
            assertTrue(ids.add(chunk.id()), "ID de chunk duplicado: " + chunk.id());
        }

        assertTrue(
                allChunks.stream().anyMatch(c -> c.text().contains("no incluyen IVA")),
                "Se perdió la regla de IVA de la intro de pricing.md"
        );

        assertTrue(
                allChunks.stream().anyMatch(c ->
                        c.sourceFile().equals("shipping.md")
                                && c.text().contains("$18.500")
                                && c.text().contains("$12.000")),
                "La sección de costos de envío debería conservar juntas las tarifas por zona"
        );

        int minChars = allChunks.stream().mapToInt(c -> c.text().length()).min().orElseThrow();
        int maxChars = allChunks.stream().mapToInt(c -> c.text().length()).max().orElseThrow();
        double avgChars = allChunks.stream().mapToInt(c -> c.text().length()).average().orElseThrow();

        System.out.printf("Corpus chunks=%d | text chars min=%d max=%d avg=%.1f%n",
                allChunks.size(), minChars, maxChars, avgChars);
    }
}
