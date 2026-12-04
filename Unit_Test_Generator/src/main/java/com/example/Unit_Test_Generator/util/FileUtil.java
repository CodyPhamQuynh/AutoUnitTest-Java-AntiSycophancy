package com.example.Unit_Test_Generator.util;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

public class FileUtil {

    private static final Pattern CLASS_NAME_PATTERN = Pattern.compile(
            "(?:public\\s+)?(?:final\\s+|abstract\\s+)?(?:class|interface|enum|record)\\s+([A-Za-z_$][A-Za-z0-9_$]*)"
    );

    private static final Pattern PACKAGE_PATTERN = Pattern.compile(
            "(?m)^\\s*package\\s+([a-zA-Z0-9_.]+)\\s*;\\s*$"
    );

    // Bộ lọc bảo mật tĩnh (Regex Filter - Hard Blocking)
    private static final Map<String, Pattern> DANGEROUS_PATTERNS = new LinkedHashMap<>();

    static {
        DANGEROUS_PATTERNS.put("Runtime.getRuntime().exec()", Pattern.compile("Runtime\\s*\\.\\s*getRuntime\\s*\\(\\s*\\)\\s*\\.\\s*exec"));
        DANGEROUS_PATTERNS.put("ProcessBuilder", Pattern.compile("\\bProcessBuilder\\b"));
        DANGEROUS_PATTERNS.put("System.exit()", Pattern.compile("System\\s*\\.\\s*exit\\s*\\("));
        DANGEROUS_PATTERNS.put("java.io.File / FileWriter / FileOutputStream", Pattern.compile("\\bjava\\.io\\.(?:File|FileInputStream|FileOutputStream|FileWriter|FileReader|RandomAccessFile)\\b"));
        DANGEROUS_PATTERNS.put("java.nio.file.Files", Pattern.compile("\\bjava\\.nio\\.file\\.Files\\b"));
        DANGEROUS_PATTERNS.put("java.net.Socket / ServerSocket / URL", Pattern.compile("\\bjava\\.net\\.(?:Socket|ServerSocket|DatagramSocket|HttpURLConnection)\\b"));
    }

    /**
     * Quét mã nguồn để phát hiện các từ khóa nguy hiểm.
     * Trả về tên từ khóa vi phạm nếu phát hiện, ngược lại trả về null.
     */
    public static String scanSecurityViolation(String code) {
        if (code == null || code.isBlank()) {
            return null;
        }
        String codeWithoutComments = stripComments(code);
        for (Map.Entry<String, Pattern> entry : DANGEROUS_PATTERNS.entrySet()) {
            if (entry.getValue().matcher(codeWithoutComments).find()) {
                return entry.getKey();
            }
        }
        return null;
    }

    public static String stripComments(String code) {
        if (code == null) return "";
        return code.replaceAll("/\\*[\\s\\S]*?\\*/", "")
                .replaceAll("//.*", "");
    }

    public static String cleanMarkdownCode(String rawCode) {
        if (rawCode == null) return "";
        String clean = rawCode.trim();
        if (clean.startsWith("```java")) {
            clean = clean.substring(7);
        } else if (clean.startsWith("```json")) {
            clean = clean.substring(7);
        } else if (clean.startsWith("```")) {
            clean = clean.substring(3);
        }
        if (clean.endsWith("```")) {
            clean = clean.substring(0, clean.length() - 3);
        }
        return clean.trim();
    }

    public static String extractClassName(String javaCode, String fallbackName) {
        if (javaCode == null || javaCode.isBlank()) {
            return fallbackName;
        }
        String withoutComments = stripComments(javaCode);
        Matcher matcher = CLASS_NAME_PATTERN.matcher(withoutComments);
        if (matcher.find()) {
            return matcher.group(1);
        }
        return fallbackName;
    }

    public static String extractPackageName(String javaCode) {
        if (javaCode == null) return null;
        String withoutComments = stripComments(javaCode);
        Matcher matcher = PACKAGE_PATTERN.matcher(withoutComments);
        if (matcher.find()) {
            return matcher.group(1).trim();
        }
        return null;
    }

    public static String normalizePackageDeclaration(String code, String targetPackage) {
        if (code == null) return "";
        String stripped = PACKAGE_PATTERN.matcher(code).replaceFirst("").trim();
        if (targetPackage == null || targetPackage.isBlank()) {
            return stripped;
        }
        return "package " + targetPackage + ";\n\n" + stripped;
    }

    /**
     * Khởi tạo thư mục dự án Maven tạm thời chứa file mã nguồn cần test, file JUnit test và pom.xml.
     */
    public static Path prepareMavenWorkspace(String javaCode, String junitCode) throws IOException {
        Path workspaceDir = Paths.get(System.getProperty("java.io.tmpdir"), "ut_generator_workspace");
        Files.createDirectories(workspaceDir);

        // Xóa sạch thư mục src và target cũ trước mỗi lần chạy
        deleteDirectoryIfExists(workspaceDir.resolve("src"));
        deleteDirectoryIfExists(workspaceDir.resolve("target"));

        String mainClassName = extractClassName(javaCode, "TargetService");
        String testClassName = extractClassName(junitCode, mainClassName + "Test");

        // Đồng bộ package giữa class gốc và class test để không bao giờ bị lỗi lệch package
        String mainPkg = extractPackageName(javaCode);
        String normalizedJavaCode = normalizePackageDeclaration(javaCode, mainPkg);
        String normalizedJunitCode = normalizePackageDeclaration(junitCode, mainPkg);

        Path mainSrcDir = workspaceDir.resolve("src/main/java");
        Path testSrcDir = workspaceDir.resolve("src/test/java");

        if (mainPkg != null && !mainPkg.isBlank()) {
            String pkgPath = mainPkg.replace('.', File.separatorChar);
            mainSrcDir = mainSrcDir.resolve(pkgPath);
            testSrcDir = testSrcDir.resolve(pkgPath);
        }

        Files.createDirectories(mainSrcDir);
        Files.createDirectories(testSrcDir);

        // Ghi file .java
        Files.writeString(mainSrcDir.resolve(mainClassName + ".java"), normalizedJavaCode, StandardCharsets.UTF_8);
        Files.writeString(testSrcDir.resolve(testClassName + ".java"), normalizedJunitCode, StandardCharsets.UTF_8);

        // Ghi file pom.xml cho dự án tạm (cấu hình JUnit 5, Mockito 5 và JaCoCo 0.8.12)
        Path pomFile = workspaceDir.resolve("pom.xml");
        Files.writeString(pomFile, buildTemporaryPomXml(), StandardCharsets.UTF_8);

        return workspaceDir;
    }

    private static void deleteDirectoryIfExists(Path dir) throws IOException {
        if (Files.exists(dir)) {
            try (Stream<Path> walk = Files.walk(dir)) {
                walk.sorted(Comparator.reverseOrder())
                        .map(Path::toFile)
                        .forEach(File::delete);
            }
        }
    }

    private static String buildTemporaryPomXml() {
        return """
                <?xml version="1.0" encoding="UTF-8"?>
                <project xmlns="http://maven.apache.org/POM/4.0.0"
                         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
                         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
                    <modelVersion>4.0.0</modelVersion>

                    <groupId>com.temp.ut</groupId>
                    <artifactId>temp-test-runner</artifactId>
                    <version>1.0-SNAPSHOT</version>

                    <properties>
                        <maven.compiler.source>17</maven.compiler.source>
                        <maven.compiler.target>17</maven.compiler.target>
                        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
                        <junit.jupiter.version>5.10.2</junit.jupiter.version>
                        <mockito.version>5.11.0</mockito.version>
                        <jacoco.version>0.8.12</jacoco.version>
                    </properties>

                    <dependencies>
                        <dependency>
                            <groupId>org.junit.jupiter</groupId>
                            <artifactId>junit-jupiter</artifactId>
                            <version>${junit.jupiter.version}</version>
                            <scope>test</scope>
                        </dependency>
                        <dependency>
                            <groupId>org.mockito</groupId>
                            <artifactId>mockito-core</artifactId>
                            <version>${mockito.version}</version>
                            <scope>test</scope>
                        </dependency>
                        <dependency>
                            <groupId>org.mockito</groupId>
                            <artifactId>mockito-junit-jupiter</artifactId>
                            <version>${mockito.version}</version>
                            <scope>test</scope>
                        </dependency>
                    </dependencies>

                    <build>
                        <plugins>
                            <plugin>
                                <groupId>org.apache.maven.plugins</groupId>
                                <artifactId>maven-compiler-plugin</artifactId>
                                <version>3.11.0</version>
                                <configuration>
                                    <source>17</source>
                                    <target>17</target>
                                    <encoding>UTF-8</encoding>
                                </configuration>
                            </plugin>

                            <plugin>
                                <groupId>org.apache.maven.plugins</groupId>
                                <artifactId>maven-surefire-plugin</artifactId>
                                <version>3.2.5</version>
                                <configuration>
                                    <testFailureIgnore>true</testFailureIgnore>
                                    <argLine>${surefireArgLine} -Dfile.encoding=UTF-8</argLine>
                                </configuration>
                            </plugin>

                            <plugin>
                                <groupId>org.jacoco</groupId>
                                <artifactId>jacoco-maven-plugin</artifactId>
                                <version>${jacoco.version}</version>
                                <executions>
                                    <execution>
                                        <id>prepare-agent</id>
                                        <goals>
                                            <goal>prepare-agent</goal>
                                        </goals>
                                        <configuration>
                                            <propertyName>surefireArgLine</propertyName>
                                        </configuration>
                                    </execution>
                                    <execution>
                                        <id>report</id>
                                        <phase>test</phase>
                                        <goals>
                                            <goal>report</goal>
                                        </goals>
                                    </execution>
                                </executions>
                            </plugin>
                        </plugins>
                    </build>
                </project>
                """;
    }
}