package com.crow.example.domain.chat.service;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.stream.Collectors;

@Component
public class TreeForFileService {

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
            description = "Show the directory tree of the workspace. " +
                    "Pass a relative path like '.' for the root, or 'src/main' for a subdirectory. " +
                    "Directories are listed before files at each level, sorted alphabetically.",
            requiresConfirmation = true
    )
    public String tree(
            @ToolParam(description = "Relative path under the workspace root. Default is '.' (the root).")
            String path,
            @ToolParam(description = "workspace path")
            Path workspaceRoot) {

        Path target = resolveSafely(path, workspaceRoot);
        if (target == null) {
            return "Error: path is outside the workspace or does not exist.";
        }
        if (!Files.isDirectory(target)) {
            return "Error: '" + path + "' is not a directory.";
        }

        // 2. 遍历并构建树形文本
        List<Path> entries;
        try {
            entries = collectEntries(target);
        } catch (IOException e) {
            return "Error reading directory: " + e.getMessage();
        }

        String treeText = renderTree(target, entries);

        // 3. 截断过长输出
//        if (treeText.length() > maxOutputChars) {
//            treeText = treeText.substring(0, maxOutputChars)
//                    + "\n... (truncated, " + treeText.length() + " chars total)";
//        }
        return treeText.isEmpty() ? "(empty directory)" : treeText;
    }

    // ------------------------------------------------------------------
    // 内部实现
    // ------------------------------------------------------------------

    private Path resolveSafely(String relativePath, Path workspaceRoot) {
        if (relativePath == null || relativePath.isBlank()) {
            relativePath = ".";
        }
        try {
            Path candidate = workspaceRoot.resolve(relativePath).normalize();
            // 关键安全检查：规范化后必须以 workspaceRoot 开头
            if (!candidate.startsWith(workspaceRoot)) {
                return null;
            }
            return Files.exists(candidate) ? candidate : null;
        } catch (InvalidPathException e) {
            return null;
        }
    }

    private List<Path> collectEntries(Path root) throws IOException {
        List<Path> result = new ArrayList<>();
        Files.walkFileTree(root, EnumSet.noneOf(FileVisitOption.class), 20,
                new SimpleFileVisitor<>() {
                    @Override
                    public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                        result.add(file);
                        return FileVisitResult.CONTINUE;
                    }

                    @Override
                    public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                        if (!dir.equals(root)) {
                            result.add(dir);
                        }
                        return FileVisitResult.CONTINUE;
                    }

                    @Override
                    public FileVisitResult visitFileFailed(Path file, IOException exc) {
                        // 无权限的条目直接跳过，不让整个 tree 失败
                        return FileVisitResult.CONTINUE;
                    }
                });
        // 按路径排序，保证输出稳定（目录和文件混排后由 renderTree 处理层级）
        result.sort(Comparator.comparing(Path::toString));
        return result;
    }

    private String renderTree(Path root, List<Path> entries) {
        if (entries.isEmpty()) {
            return "";
        }

        // 按父目录分组
        var byParent = entries.stream()
                .collect(Collectors.groupingBy(Path::getParent));

        StringBuilder sb = new StringBuilder();
        sb.append(root.getFileName() == null ? "." : root.getFileName()).append("/\n");
        renderLevel(root, byParent, "", sb);
        return sb.toString();
    }

    private void renderLevel(Path dir, java.util.Map<Path, List<Path>> byParent,
                             String prefix, StringBuilder sb) {
        List<Path> children = byParent.get(dir);
        if (children == null || children.isEmpty()) {
            return;
        }

        // 目录在前，文件在后，各自按名称排序
        List<Path> sorted = children.stream()
                .sorted(Comparator
                        .comparing((Path p) -> !Files.isDirectory(p)) // false(目录) 在前
                        .thenComparing(p -> p.getFileName().toString()))
                .toList();

        for (int i = 0; i < sorted.size(); i++) {
            Path child = sorted.get(i);
            boolean last = (i == sorted.size() - 1);
            String connector = last ? "└── " : "├── ";
            String name = child.getFileName().toString();
            boolean isDir = Files.isDirectory(child);

            sb.append(prefix).append(connector).append(name);
            if (isDir) sb.append("/");
            sb.append("\n");

            if (isDir) {
                String childPrefix = prefix + (last ? "    " : "│   ");
                renderLevel(child, byParent, childPrefix, sb);
            }
        }
    }
}