package com.example.automationagent;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Optional;

public class AutomationAgentRunner {

    public static void main(String[] args) {
        Path inputPath = args.length == 0 ? Path.of("manual-test-cases") : Path.of(args[0]);
        Path outputPath = args.length > 1 ? Path.of(args[1]) : Path.of("src/test/java");
        Path frameworkTestsPath = Path.of("src/test/java/com/example/tests");

        if (Files.notExists(inputPath)) {
            System.err.println("Input path does not exist: " + inputPath.toAbsolutePath());
            printUsage();
            return;
        }

        try {
            FrameworkStyle frameworkStyle = FrameworkInspector.inspect(frameworkTestsPath);
            Optional<OpenAIService> openAIService = OpenAIService.createFromEnvironment();

            if (Files.isDirectory(inputPath)) {
                Files.createDirectories(outputPath);
                try (DirectoryStream<Path> stream = Files.newDirectoryStream(inputPath, "*.txt")) {
                    for (Path filePath : stream) {
                        Path targetPath = determineTargetPath(filePath, outputPath);
                        generateFromFile(filePath, targetPath, frameworkStyle, openAIService, outputPath);
                    }
                }
                System.out.println("Automation scripts generated in: " + outputPath.toAbsolutePath());
        System.out.println("Tests and page objects are now written under src/test/java.");
            } else {
                Path targetPath = determineTargetPath(inputPath, outputPath);
                generateFromFile(inputPath, targetPath, frameworkStyle, openAIService, outputPath);
                System.out.println("Automation script generated at: " + targetPath.toAbsolutePath());
        System.out.println("If you want generated artifacts in a different folder, pass that as the second argument.");
            }
        } catch (IOException e) {
            System.err.println("Failed to generate automation script: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static void generateFromFile(Path inputFile, Path outputFile, FrameworkStyle frameworkStyle, Optional<OpenAIService> openAIService, Path outputPath) throws IOException {
        String manualText = Files.readString(inputFile);
        ManualTestCase manualTestCase = TestCaseParser.parse(inputFile);
        String testScript;

        if (openAIService.isPresent()) {
            try {
                String existingTests = readExistingTests(frameworkTestsPath());
                String existingPages = readExistingPages(Path.of("src/test/java/com/example/pages"));
                String className = AutomationScriptGenerator.sanitizeClassName(TestCaseParser.parse(inputFile).getTitle()) + "Test";
                String prompt = OpenAIPromptBuilder.buildPrompt(manualText, existingTests, existingPages, className, frameworkStyle);
                testScript = openAIService.get().generateAutomationScript(prompt).trim();
                if (testScript.isEmpty()) {
                    throw new IOException("OpenAI returned an empty script.");
                }
                System.out.println("Generated script for " + inputFile.getFileName() + " using OpenAI.");
            } catch (Exception e) {
                System.err.println("OpenAI generation failed, falling back to local generator: " + e.getMessage());
                testScript = AutomationScriptGenerator.generateJavaSeleniumTest(manualTestCase, frameworkStyle);
            }
        } else {
            testScript = AutomationScriptGenerator.generateJavaSeleniumTest(manualTestCase, frameworkStyle);
        }

        Path finalOutputFile = outputFile;
        if (!outputPath.toString().endsWith(".java")) {
            String className = AutomationScriptGenerator.sanitizeClassName(manualTestCase.getTitle()) + "Test";
            finalOutputFile = outputPath.resolve("com/example/tests").resolve(className + ".java");
        }

        Path baseSourceRoot = outputPath.toString().endsWith(".java") ? outputPath.getParent() : outputPath;
        writeSupportFiles(baseSourceRoot);
        writePageObjectFile(manualTestCase, baseSourceRoot, frameworkStyle);

        Files.createDirectories(finalOutputFile.getParent());
        Files.writeString(finalOutputFile, testScript, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
    }

    private static void writeSupportFiles(Path outputRoot) throws IOException {
        Path testsDir = outputRoot.resolve("com/example/tests");
        Path pagesDir = outputRoot.resolve("com/example/pages");
        Files.createDirectories(testsDir);
        Files.createDirectories(pagesDir);

        writeIfMissing(testsDir.resolve("BaseTest.java"), AutomationScriptGenerator.generateBaseTest());
        writeIfMissing(pagesDir.resolve("BasePage.java"), AutomationScriptGenerator.generateBasePage());
        writeIfMissing(pagesDir.resolve("GenericPage.java"), AutomationScriptGenerator.generateGenericPage());
    }

    private static void writePageObjectFile(ManualTestCase manualTestCase, Path outputRoot, FrameworkStyle frameworkStyle) throws IOException {
        String pageSource = AutomationScriptGenerator.generateJavaPageObject(manualTestCase, frameworkStyle);
        if (pageSource == null) {
            return;
        }

        String pageClass = AutomationScriptGenerator.determinePageClass(manualTestCase);
        Path pagesDir = outputRoot.resolve("com/example/pages");
        Files.createDirectories(pagesDir);
        Path pagePath = pagesDir.resolve(pageClass + ".java");
        writeIfMissing(pagePath, pageSource);
    }

    private static void writeIfMissing(Path path, String content) throws IOException {
        if (Files.notExists(path)) {
            Files.writeString(path, content, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        }
    }

    private static Path frameworkTestsPath() {
        return Path.of("src/test/java/com/example/tests");
    }

    private static String readExistingTests(Path testsPath) {
        StringBuilder combined = new StringBuilder();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(testsPath, "*.java")) {
            for (Path testFile : stream) {
                combined.append(Files.readString(testFile)).append("\n\n");
            }
        } catch (IOException e) {
            // if reading fails, return empty string and continue
        }
        return combined.toString();
    }

    private static String readExistingPages(Path pagesPath) {
        StringBuilder combined = new StringBuilder();
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(pagesPath, "*.java")) {
            for (Path pageFile : stream) {
                combined.append("// File: ").append(pageFile.getFileName()).append("\n");
                combined.append(Files.readString(pageFile)).append("\n\n");
            }
        } catch (IOException e) {
            // if reading fails, return empty string and continue
        }
        return combined.toString();
    }

    private static Path determineTargetPath(Path inputPath, Path outputPath) {
        if (outputPath.toString().endsWith(".java")) {
            return outputPath;
        }

        String baseName = changeExtension(inputPath.getFileName().toString(), ".java");
        return outputPath.resolve("com/example/tests").resolve(baseName);
    }

    private static String changeExtension(String fileName, String newExtension) {
        int index = fileName.lastIndexOf('.');
        if (index <= 0) {
            return fileName + newExtension;
        }
        return fileName.substring(0, index) + newExtension;
    }

    private static void printUsage() {
        System.out.println("Usage: java com.example.automationagent.AutomationAgentRunner [input-folder|input-file] [output-folder|output-file]");
        System.out.println("Defaults: input folder = manual-test-cases, output folder = src/test/java");
        System.out.println("Example: java -cp target/classes com.example.automationagent.AutomationAgentRunner manual-test-cases generated");
        System.out.println("Example: java -cp target/classes com.example.automationagent.AutomationAgentRunner manual-test-cases/login-test.txt generated/LoginTest.java");
    }
}
