package com.gaspar.desk_help_ai.chunker;

import com.gaspar.desk_help_ai.chunker.dto.Chunk;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MarkdownChunker {

    public MarkdownChunker() {}

    public List<Chunk> chunkFile(Path path) throws IOException {
        String content = Files.readString(path, StandardCharsets.UTF_8);
        return chunk(path.getFileName().toString(), content);
    }

    public List<Chunk> chunk(String sourceFile, String markdown) {
        String actualHeader = null;
        StringBuilder actualText = new StringBuilder();

        List<Chunk> chunks = new ArrayList<>();

        String[] lines = markdown.split("\n", -1);

        for(String line: lines) {
            if(line.startsWith("## ")) {
                addChunkIfValid(chunks, sourceFile, actualHeader, actualText.toString());
                actualHeader = line.substring(3);
                actualText = new StringBuilder();
            } else {
                actualText.append(line).append("\n");
            }
        }

        addChunkIfValid(chunks, sourceFile, actualHeader, actualText.toString());
        return chunks;
    }

    private void addChunkIfValid(List<Chunk> chunks, String sourceFile, String heading, String rawBody) {
        String body = rawBody.trim();

        if (body.isEmpty()) {
            return;
        }

        if (heading == null) {
            chunks.add(new Chunk(sourceFile + "#Intro", sourceFile, "Intro", body));
        } else {
            chunks.add(new Chunk(sourceFile + "#" + heading, sourceFile, heading, heading + "\n\n" + body));
        }
    }

}
