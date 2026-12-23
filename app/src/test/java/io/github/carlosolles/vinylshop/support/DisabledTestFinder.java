package io.github.carlosolles.vinylshop.support;

import com.sun.source.tree.AnnotationTree;
import com.sun.source.tree.ClassTree;
import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.tree.MethodInvocationTree;
import com.sun.source.tree.MethodTree;
import com.sun.source.tree.Tree;
import com.sun.source.util.JavacTask;
import com.sun.source.util.TreePath;
import com.sun.source.util.TreePathScanner;
import com.sun.source.util.Trees;
import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaFileObject;
import javax.tools.SimpleJavaFileObject;
import javax.tools.ToolProvider;

/**
 * Finds JUnit tests that are switched off, or that can switch themselves off, by reading
 * their source code. Used by {@link NoDisabledTestsTest}.
 *
 * <p>The sources and not a run, because a run only knows the tests it was going to execute
 * on that machine (docs/test-strategy.md, "Disabled tests"). They are read with the parser
 * of the JDK's own compiler, not with a text search: it is not confused by comments and
 * strings, and it knows which class and method an annotation belongs to.
 * https://docs.oracle.com/en/java/javase/25/docs/api/jdk.compiler/com/sun/source/util/package-summary.html
 */
final class DisabledTestFinder {

    /**
     * {@code @Disabled} and the conditions of JUnit and Spring, which all start with one of
     * these two words, so a new condition needs no change here. {@code @Ignore} is JUnit 4's.
     * https://docs.junit.org/6.1.3/writing-tests/conditional-test-execution.html
     */
    private static final Pattern DISABLING_ANNOTATION = Pattern.compile("(Disabled|Enabled)\\w*|Ignore");

    /** The methods of JUnit's and AssertJ's {@code Assumptions}: they skip a test from inside. */
    private static final Pattern ASSUMPTION = Pattern.compile("assum(e|ing)[A-Z]\\w*|abort");

    private DisabledTestFinder() {
    }

    /** One line per finding, in all the test sources: {@code CartTest.name: @Disabled (file:line)}. */
    static List<String> findInRepository(Path repository) throws IOException {
        List<String> findings = new ArrayList<>();
        for (Path source : testSources(repository)) {
            String file = repository.relativize(source).toString().replace('\\', '/');
            findings.addAll(find(file, Files.readString(source)));
        }
        return findings;
    }

    /** The Java files of every source set but {@code main}, in every folder with a Gradle build file. */
    static List<Path> testSources(Path repository) throws IOException {
        List<Path> sources = new ArrayList<>();
        for (Path module : children(repository)) {
            if (!Files.exists(module.resolve("build.gradle.kts")) || !Files.isDirectory(module.resolve("src"))) {
                continue;
            }
            for (Path sourceSet : children(module.resolve("src"))) {
                Path java = sourceSet.resolve("java");
                if (sourceSet.endsWith("main") || !Files.isDirectory(java)) {
                    continue;
                }
                try (Stream<Path> files = Files.walk(java)) {
                    files.filter(file -> file.toString().endsWith(".java")).sorted().forEach(sources::add);
                }
            }
        }
        return sources;
    }

    /** The findings in one source file; {@code file} is only used to say where they are. */
    static List<String> find(String file, String source) {
        DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
        // The parser resolves no names, so it needs no classpath. By default it would open
        // the whole test classpath for every file: 12 seconds instead of less than one.
        JavacTask compiler = (JavacTask) ToolProvider.getSystemJavaCompiler().getTask(
                null, null, diagnostics, List.of("-classpath", ""), null, List.of(new SourceText(source)));
        Finder finder = new Finder(file, Trees.instance(compiler));
        try {
            compiler.parse().forEach(unit -> finder.scan(unit, null));
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read " + file, e);
        }
        diagnostics.getDiagnostics().stream()
                .filter(diagnostic -> diagnostic.getKind() == Diagnostic.Kind.ERROR)
                .findFirst()
                .ifPresent(error -> {
                    throw new IllegalStateException("Cannot parse " + file + ": " + error);
                });
        return finder.findings;
    }

    private static List<Path> children(Path folder) throws IOException {
        try (Stream<Path> children = Files.list(folder)) {
            return children.filter(Files::isDirectory).sorted().toList();
        }
    }

    private static final class Finder extends TreePathScanner<Void, Void> {

        private final List<String> findings = new ArrayList<>();
        private final String file;
        private final Trees trees;

        private Finder(String file, Trees trees) {
            this.file = file;
            this.trees = trees;
        }

        @Override
        public Void visitAnnotation(AnnotationTree annotation, Void unused) {
            String name = simpleName(annotation.getAnnotationType());
            if (DISABLING_ANNOTATION.matcher(name).matches()) {
                report("@" + name, annotation);
            }
            return super.visitAnnotation(annotation, unused);
        }

        @Override
        public Void visitMethodInvocation(MethodInvocationTree call, Void unused) {
            String name = simpleName(call.getMethodSelect());
            if (ASSUMPTION.matcher(name).matches()) {
                report(name + "()", call);
            }
            return super.visitMethodInvocation(call, unused);
        }

        private void report(String what, Tree tree) {
            // The classes and the method around the finding, outermost first.
            Deque<String> names = new ArrayDeque<>();
            for (TreePath path = getCurrentPath(); path != null; path = path.getParentPath()) {
                if (path.getLeaf() instanceof MethodTree method) {
                    names.addFirst(method.getName().toString());
                } else if (path.getLeaf() instanceof ClassTree type) {
                    names.addFirst(type.getSimpleName().toString());
                }
            }
            CompilationUnitTree unit = getCurrentPath().getCompilationUnit();
            long line = unit.getLineMap().getLineNumber(trees.getSourcePositions().getStartPosition(unit, tree));
            findings.add("%s: %s (%s:%d)".formatted(String.join(".", names), what, file, line));
        }

        /** {@code Disabled} for {@code org.junit.jupiter.api.Disabled}. */
        private static String simpleName(Tree name) {
            String text = name.toString();
            return text.substring(text.lastIndexOf('.') + 1);
        }
    }

    /** Source code in memory, as the compiler wants it. */
    private static final class SourceText extends SimpleJavaFileObject {

        private final String text;

        private SourceText(String text) {
            super(URI.create("string:///Source.java"), Kind.SOURCE);
            this.text = text;
        }

        @Override
        public CharSequence getCharContent(boolean ignoreEncodingErrors) {
            return text;
        }
    }
}
