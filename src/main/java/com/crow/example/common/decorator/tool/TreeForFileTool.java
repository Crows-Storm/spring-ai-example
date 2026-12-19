package com.crow.example.common.decorator.tool;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

@Component
public class TreeForFileTool {

//    private final Path workspaceRoot;

    //    public TreeForFileService(Path workspaceRoot) {
//        this(workspaceRoot, 3, 8000);
//    }
//
//    public TreeForFileService(Path workspace, int maxDepth, int maxOutputChars) {
//        this.workspaceRoot = workspace.toAbsolutePath().normalize();
//        this.maxDepth = maxDepth;
//        this.maxOutputChars = maxOutputChars;
//    }

    @Tool(
            name = "tree",
            description = "Show the directory tree. " +
                    "Pass an absolute or relative path like '.' or '/Users/crow/project'. " +
                    "Directories are listed before files at each level, sorted alphabetically.",
            requiresConfirmation = true
    )
    public String tree(
            @ToolParam(description = "Directory path to display. Default is '.' (current working directory).")
            String path
    ) {
        Path target = Path.of(path == null || path.isBlank() ? "." : path)
                .toAbsolutePath().normalize();

        if (!Files.isDirectory(target)) {
            return "Error: '" + path + "' is not a directory.";
        }

        try {
            List<Path> entries = collectEntries(target);
            String treeText = renderTree(target, entries);
            return treeText.isEmpty() ? "(empty directory)" : treeText;
        } catch (IOException e) {
            return "Error reading directory: " + e.getMessage();
        }
    }

    private List<Path> collectEntries(Path dir) throws IOException {
        try (Stream<Path> stream = Files.list(dir)) {
            return stream
                    .filter(p -> !p.getFileName().toString().matches("\\.(git|target|\\.idea|\\.mvn)"))
                    .sorted(Comparator
                            .comparing((Path p) -> !Files.isDirectory(p))
                            .thenComparing(p -> p.getFileName().toString().toLowerCase()))
                    .collect(Collectors.toList());
        }
    }

    private String renderTree(Path root, List<Path> entries) {
        StringBuilder sb = new StringBuilder(".\n");
        Set<Path> rendered = new HashSet<>();
        rendered.add(root);
        for (int i = 0; i < entries.size(); i++) {
            Path entry = entries.get(i);
            boolean last = (i == entries.size() - 1);
            sb.append(last ? "└── " : "├── ").append(entry.getFileName()).append("\n");
            if (Files.isDirectory(entry) && rendered.add(entry)) {
                try { renderChildren(entry, collectEntries(entry), sb, "    ", rendered); }
                catch (IOException ignored) {}
            }
        }
        return sb.toString();
    }

    private void renderChildren(Path parent, List<Path> children, StringBuilder sb,
                                String indent, Set<Path> rendered) {
        for (int i = 0; i < children.size(); i++) {
            Path child = children.get(i);
            boolean last = (i == children.size() - 1);
            sb.append(indent).append(last ? "└── " : "├── ").append(child.getFileName()).append("\n");
            if (Files.isDirectory(child) && rendered.add(child)) {
                try {
                    renderChildren(child, collectEntries(child), sb,
                            indent + (last ? "    " : "│   "), rendered);
                } catch (IOException ignored) {}
            }
        }
    }
}