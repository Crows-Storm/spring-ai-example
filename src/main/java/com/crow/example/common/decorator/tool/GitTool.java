package com.crow.example.common.decorator.tool;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Service for executing local git commands inside the project repository.
 * All commands run through ProcessBuilder with the repository root as working directory.
 * No JGit dependency is used; the system git executable must be available.
 */
@Slf4j
@Service
public class GitTool {

    /**
     * Absolute path to the git executable.
     * Defaults to "git", which relies on the system PATH.
     * Override this if git is not on PATH (e.g. Windows: "C:\\Program Files\\Git\\bin\\git.exe").
     */
    @Value("${git.executable:git}") // maybe use workspace or system PATH the command
    private String gitExecutable;

    /**
     * Root directory of the Git repository.
     * Defaults to the current working directory of the Spring Boot process.
     * Set an explicit path if the repo is elsewhere.
     */
    @Value("${git.repo-root:.}")
    private String repoRoot;

    /** Timeout for a single git command, in seconds. */
    private static final long TIMEOUT_SECONDS = 60;

    // ------------------------------------------------------------------
    // Public git operations
    // ------------------------------------------------------------------

    /**
     * Create a new branch from a source branch and switch to it.
     * Equivalent to: git checkout -b <newBranch> <sourceBranch>
     *
     * Confirmation is required because this mutates the working tree state.
     *
     * @param newBranch    name of the new branch (e.g. "devint-v1")
     * @param sourceBranch name of the source branch (e.g. "devint")
     * @return command output summary
     */
    @Tool(description = "Create a new git branch from a source branch and switch to it.",
            requiresConfirmation = true)
    public String gitCreateBranch(String newBranch, String sourceBranch) {
        String output = runGit("checkout", "-b", newBranch, sourceBranch);
        return "Branch '" + newBranch + "' created from '" + sourceBranch + "'. " + output;
    }

    /**
     * Switch to an existing branch.
     * Equivalent to: git checkout <branch>
     */
    public String gitCheckOut(String branch) {
        String output = runGit("checkout", branch);
        return "Switched to branch '" + branch + "'. " + output;
    }

    /**
     * Stage all changes in the repository.
     * Equivalent to: git add -A
     * Confirmation is required because staging affects the index.
     */
    @Tool(description = "Stage all changes in the repository.",
            requiresConfirmation = true)
    public String gitAddAll() {
        String output = runGit("add", "-A");
        return "All changes staged. " + output;
    }

    /**
     * Commit staged changes with a message.
     * Equivalent to: git commit -m <message>
     *
     * Commit staged changes with the given message.
     * Confirmation is required because commit writes to the repository history.
     */
    @Tool(description = "Commit staged changes with the given message.",
            requiresConfirmation = true)
    public String gitCommit(String message) {
        String output = runGit("commit", "-m", message);
        return "Committed with message: " + message + ". " + output;
    }

    /**
     * Push the current branch to the remote.
     * Equivalent to: git push
     *
     * Confirmation is required because push changes the remote state.
     */
    @Tool(description = "Push the current branch to the remote.",
            requiresConfirmation = true)
    public String gitPush() {
        String output = runGit("push");
        return "Pushed to remote. " + output;
    }

    /**
     * Get the name of the currently checked-out branch.
     * Equivalent to: git rev-parse --abbrev-ref HEAD
     *
     * Read-only query: get the current branch name.
     * No confirmation is needed because it does not mutate anything.
     */
    @Tool(description = "Get the name of the currently checked-out git branch.")
    public String currentBranch() {
        return runGit("rev-parse", "--abbrev-ref", "HEAD").trim();
    }

    // ------------------------------------------------------------------
    // Core execution logic
    // ------------------------------------------------------------------

    /**
     * Run a git command in the configured repository directory and return its stdout.
     * <p>
     * Important details:
     * - The working directory is always set to the repository root, otherwise git
     *   commands run in the JVM's current directory and may affect the wrong repo.
     * - stdout and stderr are merged so reading a single stream is sufficient and
     *   the child process cannot block on a full error buffer.
     * - The process output is fully consumed before waitFor().
     *
     * @param args git sub-command and arguments, e.g. ("checkout", "-b", "x", "main")
     * @return trimmed stdout + stderr combined
     * @throws GitCommandException if the command exits with a non-zero code or times out
     */
    private String runGit(String... args) {
        List<String> command = new ArrayList<>();
        command.add(gitExecutable);
        for (String arg : args) {
            command.add(arg);
        }

        ProcessBuilder pb = new ProcessBuilder(command)
                .directory(new File(repoRoot).getAbsoluteFile())   // critical: run inside the repo
                .redirectErrorStream(true);                         // merge stderr into stdout

        log.debug("Executing git command: {} (cwd={})", String.join(" ", command), repoRoot);

        try {
            Process process = pb.start();

            // Must consume the output before waitFor(), otherwise the process may block.
            StringBuilder output = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    output.append(line).append(System.lineSeparator());
                    log.debug("[git] {}", line);
                }
            }

            boolean finished = process.waitFor(TIMEOUT_SECONDS, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                throw new GitCommandException("Git command timed out after "
                        + TIMEOUT_SECONDS + "s: " + String.join(" ", command));
            }

            int exitCode = process.exitValue();
            String result = output.toString().trim();

            if (exitCode != 0) {
                throw new GitCommandException(
                        "Git command failed (exit " + exitCode + "): "
                                + String.join(" ", command)
                                + System.lineSeparator() + result);
            }
            return result;

        } catch (IOException e) {
            throw new GitCommandException("Failed to start git command: "
                    + String.join(" ", command), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new GitCommandException("Git command interrupted: "
                    + String.join(" ", command), e);
        }
    }

    // ------------------------------------------------------------------
    // Custom exception
    // ------------------------------------------------------------------

    /** Unchecked exception raised when a git command fails or times out. */
    public static class GitCommandException extends RuntimeException {
        public GitCommandException(String message) {
            super(message);
        }

        public GitCommandException(String message, Throwable cause) {
            super(message, cause);
        }
    }
}