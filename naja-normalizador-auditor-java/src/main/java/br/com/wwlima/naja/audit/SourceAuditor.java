package br.com.wwlima.naja.audit;

import com.sun.source.tree.BinaryTree;
import com.sun.source.tree.BreakTree;
import com.sun.source.tree.CatchTree;
import com.sun.source.tree.CompilationUnitTree;
import com.sun.source.tree.ConditionalExpressionTree;
import com.sun.source.tree.ContinueTree;
import com.sun.source.tree.DoWhileLoopTree;
import com.sun.source.tree.EnhancedForLoopTree;
import com.sun.source.tree.ExpressionStatementTree;
import com.sun.source.tree.ForLoopTree;
import com.sun.source.tree.IdentifierTree;
import com.sun.source.tree.IfTree;
import com.sun.source.tree.ImportTree;
import com.sun.source.tree.LambdaExpressionTree;
import com.sun.source.tree.LiteralTree;
import com.sun.source.tree.MemberSelectTree;
import com.sun.source.tree.MethodTree;
import com.sun.source.tree.StatementTree;
import com.sun.source.tree.SwitchExpressionTree;
import com.sun.source.tree.SwitchTree;
import com.sun.source.tree.Tree;
import com.sun.source.tree.WhileLoopTree;
import com.sun.source.util.JavacTask;
import com.sun.source.util.TreePath;
import com.sun.source.util.TreePathScanner;
import com.sun.source.util.TreeScanner;
import com.sun.source.util.Trees;

import javax.tools.Diagnostic;
import javax.tools.DiagnosticCollector;
import javax.tools.JavaFileObject;
import javax.tools.StandardJavaFileManager;
import javax.tools.ToolProvider;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Analisador estático de arquivos-fonte Java baseado na AST pública do compilador Javac. Calcula complexidade cognitiva por método, encontra literais de texto duplicados e estima imports sem uso por nome simples; não modifica os arquivos analisados.
 */
public final class SourceAuditor {
/**
 * Constrói a instância e inicializa as dependências necessárias para a responsabilidade desta classe.
 * @return resultado produzido pela operação
 */
    private SourceAuditor() { }
/**
 * Inicia o ciclo de vida JavaFX e encaminha os argumentos recebidos para a aplicação.
 * @param args valor utilizado pela operação conforme o papel indicado pelo parâmetro
 */

    public static void main(String[] args) {
        if (args.length < 1 || args.length > 2) {
            usage();
            System.exit(2);
        }
        Path source = Paths.get(args[0]);
        int threshold = 15;
        if (args.length == 2) {
            String value = args[1].startsWith("--threshold=")
                    ? args[1].substring("--threshold=".length()) : args[1];
            try {
                threshold = Integer.parseInt(value);
                if (threshold < 0) throw new NumberFormatException();
            } catch (NumberFormatException ex) {
                System.err.println("Limiar inválido. Informe um inteiro >= 0.");
                System.exit(2);
            }
        }
        if (!source.toString().endsWith(".java") || !java.nio.file.Files.isRegularFile(source)) {
            System.err.println("Informe o caminho de um arquivo .java existente.");
            System.exit(2);
        }
        try {
            var report = analyzeFile(source, threshold);
            System.out.print(report.report());
            if (report.hasParseErrors()) System.exit(2);
            if (report.hasFindings()) System.exit(1);
        } catch (IOException ex) {
            System.err.println("Não foi possível ler/analisar o arquivo: " + ex.getMessage());
            System.exit(2);
        }
    }
/**
 * Imprime a forma de uso da interface de linha de comando e os códigos de saída possíveis.
 */

    private static void usage() {
        System.out.println("Uso: java SourceAuditor.java <arquivo.java> [--threshold=15]");
        System.out.println("Código de saída: 0 sem achados; 1 com achados; 2 com erro de uso/análise.");
    }
/**
 * Analisa um fonte Java existente sem o alterar e devolve o relatório de um arquivo, lançando erro quando o caminho ou o limiar são inválidos.
 * @param source valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @param threshold valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @return resultado produzido pela operação
 * @throws IOException quando a operação não pode concluir a tarefa solicitada
 */

    public static br.com.wwlima.naja.domain.AuditFileReport analyzeFile(Path source, int threshold) throws IOException {
        if (source == null || !source.toString().toLowerCase(java.util.Locale.ROOT).endsWith(".java")
                || !java.nio.file.Files.isRegularFile(source)) {
            throw new IOException("Informe o caminho de um arquivo .java existente.");
        }
        if (threshold < 0) throw new IllegalArgumentException("O limiar deve ser maior ou igual a zero.");
        Analysis analysis = analyze(source, threshold);
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (PrintStream output = new PrintStream(buffer, true, StandardCharsets.UTF_8)) {
            printReport(analysis, output);
        }
        return new br.com.wwlima.naja.domain.AuditFileReport(
                source, buffer.toString(StandardCharsets.UTF_8), analysis.hasFindings(), !analysis.parseErrors.isEmpty());
    }
/**
 * Executa Javac em modo de análise sintática sem processamento de anotações, percorre a AST para coletar achados e agrega diagnósticos de sintaxe.
 * @param source valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @param threshold valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @return resultado produzido pela operação
 * @throws IOException quando a operação não pode concluir a tarefa solicitada
 */

    private static Analysis analyze(Path source, int threshold) throws IOException {
        var compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) throw new IOException("JDK não encontrado; instale um JDK, não apenas um JRE.");
        DiagnosticCollector<JavaFileObject> diagnostics = new DiagnosticCollector<>();
        try (StandardJavaFileManager fileManager = compiler.getStandardFileManager(diagnostics, null, null)) {
            Iterable<? extends JavaFileObject> files = fileManager.getJavaFileObjects(source.toFile());
            JavacTask task = (JavacTask) compiler.getTask(null, fileManager, diagnostics,
                    List.of("-proc:none"), null, files);
            var units = task.parse();
            Trees trees = Trees.instance(task);
            Analysis result = new Analysis(source, threshold);
            for (CompilationUnitTree unit : units) {
                result.lineMap = unit.getLineMap();
                new MethodCollector(result, trees).scan(unit, null);
                new LiteralCollector(result, trees).scan(unit, null);
                new ImportAndUseCollector(result, trees).scan(unit, null);
            }
            for (Diagnostic<?> diagnostic : diagnostics.getDiagnostics()) {
                if (diagnostic.getKind() == Diagnostic.Kind.ERROR) {
                    result.parseErrors.add("linha " + diagnostic.getLineNumber() + ": " + diagnostic.getMessage(null));
                }
            }
            return result;
        }
    }
/**
 * Escreve no fluxo recebido as seções de complexidade, literais duplicados, imports e erros de sintaxe da análise concluída.
 * @param a valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @param out valor utilizado pela operação conforme o papel indicado pelo parâmetro
 */

    private static void printReport(Analysis a, PrintStream out) {
        out.println("Análise estática: " + a.source);
        out.println("Limiar de complexidade cognitiva: " + a.threshold);
        out.println();

        out.println("COMPLEXIDADE COGNITIVA");
        if (a.methods.isEmpty()) out.println("  Nenhum método encontrado.");
        else {
            for (MethodFinding method : a.methods) {
                String flag = method.score > a.threshold ? " [ACIMA DO LIMIAR]" : "";
                out.printf("  linha %d | %s | score %d%s%n", method.line, method.name, method.score, flag);
            }
            long excessive = a.methods.stream().filter(m -> m.score > a.threshold).count();
            out.printf("  Métodos acima do limiar: %d/%d%n", excessive, a.methods.size());
        }

        out.println("\nTEXTOS LITERAIS DUPLICADOS");
        if (a.duplicates.isEmpty()) out.println("  Nenhum texto literal duplicado encontrado.");
        else for (Map.Entry<String, List<Integer>> e : a.duplicates.entrySet())
            out.printf("  %d ocorrências, linhas %s | %s%n", e.getValue().size(), e.getValue(), quote(e.getKey()));

        out.println("\nIMPORTS SEM USO (heurística por nome simples)");
        if (a.unusedImports.isEmpty()) out.println("  Nenhum import não utilizado detectado.");
        else for (ImportFinding finding : a.unusedImports)
            out.printf("  linha %d | %s%n", finding.line, finding.name);
        if (!a.uncheckableWildcardImports.isEmpty()) {
            out.println("  Imports com curinga não verificados: " + String.join(", ", a.uncheckableWildcardImports));
        }
        if (!a.parseErrors.isEmpty()) {
            out.println("\nERROS DE SINTAXE");
            for (String error : a.parseErrors) out.println("  " + error);
        }
    }
/**
 * Escapa caracteres de controle para exibição segura em uma linha e reduz textos excessivamente longos no relatório.
 * @param text valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @return resultado produzido pela operação
 */

    private static String quote(String text) {
        String compact = text.replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t");
        if (compact.length() > 100) compact = compact.substring(0, 97) + "...";
        return "\"" + compact + "\"";
    }

    /**
     * Acumula os dados intermediários da AST de um único arquivo durante a análise, incluindo métodos, literais, imports e diagnósticos.
     */
    private static final class Analysis {
        final Path source;
        final int threshold;
        com.sun.source.tree.LineMap lineMap;
        final List<MethodFinding> methods = new ArrayList<>();
        final Map<String, List<Integer>> literals = new HashMap<>();
        final List<ImportFinding> unusedImports = new ArrayList<>();
        final List<String> uncheckableWildcardImports = new ArrayList<>();
        final List<String> parseErrors = new ArrayList<>();
        Map<String, List<Integer>> duplicates = Map.of();
        Analysis(Path source, int threshold) { this.source = source; this.threshold = threshold; }
        boolean hasFindings() {
            return methods.stream().anyMatch(m -> m.score > threshold) || !duplicates.isEmpty() || !unusedImports.isEmpty();
        }
        long line(Tree tree, Trees trees, TreePath path) {
            return trees.getSourcePositions().getStartPosition(path.getCompilationUnit(), tree) < 0 ? -1
                    : path.getCompilationUnit().getLineMap().getLineNumber(
                    trees.getSourcePositions().getStartPosition(path.getCompilationUnit(), tree));
        }
        void finalizeDuplicates() {
            Map<String, List<Integer>> found = new java.util.TreeMap<>();
            literals.forEach((text, lines) -> { if (lines.size() > 1 && !text.isBlank()) found.put(text, lines); });
            duplicates = found;
        }
    }

    /**
     * Armazena linha, nome e pontuação de complexidade cognitiva de um método encontrado.
     */
/**
 * Executa a operação MethodFinding no contexto desta classe, aplicando as validações e preservando as invariantes do componente.
 * @param line valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @param name valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @param score valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @return resultado produzido pela operação
 */
    private record MethodFinding(long line, String name, int score) { }
    /**
     * Armazena a linha de origem e o nome qualificado de um import possivelmente sem uso.
     */
/**
 * Executa a operação ImportFinding no contexto desta classe, aplicando as validações e preservando as invariantes do componente.
 * @param line valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @param name valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @return resultado produzido pela operação
 */
    private record ImportFinding(long line, String name) { }

    /**
     * Percorre a AST e cria um achado de complexidade para cada método com corpo.
     */
    private static final class MethodCollector extends TreePathScanner<Void, Void> {
        private final Analysis result;
        private final Trees trees;
        MethodCollector(Analysis result, Trees trees) { this.result = result; this.trees = trees; }
/**
 * Calcula a complexidade cognitiva para cada método que possui corpo e registra sua linha, nome e pontuação.
 * @param node valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @param unused valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @return resultado produzido pela operação
 */
        @Override public Void visitMethod(MethodTree node, Void unused) {
            if (node.getBody() != null) {
                long line = result.line(node, trees, getCurrentPath());
                int score = new CognitiveScorer().score(node.getBody());
                String name = node.getName().toString();
                result.methods.add(new MethodFinding(line, name, score));
            }
            return super.visitMethod(node, unused);
        }
    }

    /**
     * Implementa o cálculo estrutural de complexidade cognitiva com base em decisões, operadores lógicos e níveis de aninhamento.
     */
    private static final class CognitiveScorer extends TreeScanner<Void, Void> {
        private int score;
        private int nesting;
        private int logicalDepth;
        private Tree.Kind activeLogical;
        int score(Tree body) { scan(body, null); return score; }
/**
 * Incrementa a pontuação de complexidade considerando também o nível atual de aninhamento.
 */
        private void add() { score += 1 + nesting; }
/**
 * Visita uma árvore filha com profundidade de aninhamento acrescida e restaura a profundidade mesmo se a visita falhar.
 * @param tree valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @return resultado produzido pela operação
 */
        private Void nested(Tree tree) { nesting++; try { return scan(tree, null); } finally { nesting--; } }
/**
 * Pontua a decisão condicional e analisa condição, ramo principal e ramo alternativo, aumentando a profundidade nos blocos aninhados.
 * @param n valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @param p valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @return resultado produzido pela operação
 */
        @Override public Void visitIf(IfTree n, Void p) {
            add(); scan(n.getCondition(), p); nested(n.getThenStatement());
            if (n.getElseStatement() != null) {
                if (n.getElseStatement() instanceof IfTree) scan(n.getElseStatement(), p);
                else nested(n.getElseStatement());
            }
            return null;
        }
/**
 * Pontua laços for e visita inicializadores, condição, atualizações e corpo, levando o aninhamento do laço em conta.
 * @param n valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @param p valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @return resultado produzido pela operação
 */
        @Override public Void visitForLoop(ForLoopTree n, Void p) {
            add(); nesting++;
            for (StatementTree init : n.getInitializer()) scan(init, p);
            scan(n.getCondition(), p);
            for (ExpressionStatementTree update : n.getUpdate()) scan(update, p);
            scan(n.getStatement(), p); nesting--; return null;
        }
/**
 * Pontua o for-each, percorre variável e expressão iterável e visita o corpo no nível de aninhamento apropriado.
 * @param n valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @param p valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @return resultado produzido pela operação
 */
        @Override public Void visitEnhancedForLoop(EnhancedForLoopTree n, Void p) {
            add(); scan(n.getVariable(), p); scan(n.getExpression(), p); return nested(n.getStatement());
        }
/**
 * Pontua o while e analisa sua condição e corpo como estrutura aninhada.
 * @param n valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @param p valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @return resultado produzido pela operação
 */
        @Override public Void visitWhileLoop(WhileLoopTree n, Void p) {
            add(); nesting++; scan(n.getCondition(), p); scan(n.getStatement(), p); nesting--; return null;
        }
/**
 * Pontua o do-while e visita corpo e condição dentro do contexto de aninhamento do laço.
 * @param n valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @param p valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @return resultado produzido pela operação
 */
        @Override public Void visitDoWhileLoop(DoWhileLoopTree n, Void p) {
            add(); nesting++; scan(n.getStatement(), p); scan(n.getCondition(), p); nesting--; return null;
        }
/**
 * Pontua o bloco catch e analisa parâmetro e bloco de tratamento com profundidade adicional.
 * @param n valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @param p valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @return resultado produzido pela operação
 */
        @Override public Void visitCatch(CatchTree n, Void p) {
            add(); scan(n.getParameter(), p); return nested(n.getBlock());
        }
/**
 * Pontua a estrutura switch e visita cada caso como caminho aninhado.
 * @param n valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @param p valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @return resultado produzido pela operação
 */
        @Override public Void visitSwitch(SwitchTree n, Void p) { add(); scan(n.getExpression(), p); for (Tree switchCase : n.getCases()) nested(switchCase); return null; }
/**
 * Pontua uma switch expression e visita cada braço/caso, incluindo expressões resultantes.
 * @param n valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @param p valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @return resultado produzido pela operação
 */
        @Override public Void visitSwitchExpression(SwitchExpressionTree n, Void p) { add(); scan(n.getExpression(), p); for (Tree switchCase : n.getCases()) nested(switchCase); return null; }
/**
 * Pontua o operador ternário e visita condição e alternativas como ramificações aninhadas.
 * @param n valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @param p valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @return resultado produzido pela operação
 */
        @Override public Void visitConditionalExpression(ConditionalExpressionTree n, Void p) {
            add(); scan(n.getCondition(), p); nested(n.getTrueExpression()); nested(n.getFalseExpression()); return null;
        }
/**
 * Analisa o corpo da lambda com profundidade adicional, refletindo a estrutura de controle encapsulada.
 * @param n valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @param p valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @return resultado produzido pela operação
 */
        @Override public Void visitLambdaExpression(LambdaExpressionTree n, Void p) { return nested(n.getBody()); }
/**
 * Acrescenta complexidade quando a instrução break contém rótulo explícito.
 * @param n valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @param p valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @return resultado produzido pela operação
 */
        @Override public Void visitBreak(BreakTree n, Void p) { if (n.getLabel() != null) add(); return null; }
/**
 * Acrescenta complexidade quando a instrução continue contém rótulo explícito.
 * @param n valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @param p valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @return resultado produzido pela operação
 */
        @Override public Void visitContinue(ContinueTree n, Void p) { if (n.getLabel() != null) add(); return null; }
/**
 * Conta mudanças de sequência em operadores lógicos AND/OR e visita operandos, evitando somar cada operador homogêneo da cadeia como uma decisão independente.
 * @param n valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @param p valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @return resultado produzido pela operação
 */
        @Override public Void visitBinary(BinaryTree n, Void p) {
            Tree.Kind kind = n.getKind();
            boolean logical = kind == Tree.Kind.CONDITIONAL_AND || kind == Tree.Kind.CONDITIONAL_OR;
            if (!logical) return super.visitBinary(n, p);
            Tree.Kind previous = activeLogical;
            if (logicalDepth == 0 || previous != kind) score++;
            logicalDepth++;
            activeLogical = kind;
            scan(n.getLeftOperand(), p);
            scan(n.getRightOperand(), p);
            logicalDepth--;
            activeLogical = logicalDepth == 0 ? null : previous;
            return null;
        }
    }

    /**
     * Percorre a unidade sintática e coleta os literais String e suas linhas de ocorrência.
     */
    private static final class LiteralCollector extends TreePathScanner<Void, Void> {
        private final Analysis result;
        private final Trees trees;
        LiteralCollector(Analysis result, Trees trees) { this.result = result; this.trees = trees; }
/**
 * Registra o conteúdo e a linha de cada literal String para detectar repetições no arquivo.
 * @param node valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @param unused valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @return resultado produzido pela operação
 */
        @Override public Void visitLiteral(LiteralTree node, Void unused) {
            if (node.getValue() instanceof String text) {
                long line = result.line(node, trees, getCurrentPath());
                result.literals.computeIfAbsent(text, _ -> new ArrayList<>()).add((int) line);
            }
            return super.visitLiteral(node, unused);
        }
/**
 * Visita os nós Java compiláveis da unidade e finaliza o conjunto de literais repetidos após a coleta.
 * @param node valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @param unused valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @return resultado produzido pela operação
 */
        @Override public Void visitCompilationUnit(CompilationUnitTree node, Void unused) {
            Void value = super.visitCompilationUnit(node, unused);
            result.finalizeDuplicates();
            return value;
        }
    }

    /**
     * Compara imports explícitos com identificadores da AST, preservando imports curinga como casos não verificáveis pela heurística.
     */
    private static final class ImportAndUseCollector extends TreePathScanner<Void, Void> {
        private final Analysis result;
        private final Trees trees;
        private final Set<String> references = new HashSet<>();
        private final List<ImportTree> imports = new ArrayList<>();
        ImportAndUseCollector(Analysis result, Trees trees) { this.result = result; this.trees = trees; }
/**
 * Guarda cada declaração de import para comparar seu nome simples com os identificadores usados no código.
 * @param node valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @param unused valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @return resultado produzido pela operação
 */
        @Override public Void visitImport(ImportTree node, Void unused) { imports.add(node); return null; }
/**
 * Registra um identificador encontrado no código como possível referência a um import.
 * @param node valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @param unused valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @return resultado produzido pela operação
 */
        @Override public Void visitIdentifier(IdentifierTree node, Void unused) { references.add(node.getName().toString()); return super.visitIdentifier(node, unused); }
/**
 * Registra o componente final de uma seleção qualificada como possível referência a um import.
 * @param node valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @param unused valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @return resultado produzido pela operação
 */
        @Override public Void visitMemberSelect(MemberSelectTree node, Void unused) {
            references.add(node.getIdentifier().toString());
            return super.visitMemberSelect(node, unused);
        }
/**
 * Visita os nós Java compiláveis da unidade e finaliza o conjunto de literais repetidos após a coleta.
 * @param node valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @param unused valor utilizado pela operação conforme o papel indicado pelo parâmetro
 * @return resultado produzido pela operação
 */
        @Override public Void visitCompilationUnit(CompilationUnitTree node, Void unused) {
            imports.addAll(node.getImports());
            for (Tree type : node.getTypeDecls()) scan(type, null);
            for (ImportTree imp : imports) {
                String qualified = imp.getQualifiedIdentifier().toString();
                boolean isStatic = imp.isStatic();
                if (qualified.endsWith(".*")) {
                    result.uncheckableWildcardImports.add((isStatic ? "static " : "") + qualified);
                    continue;
                }
                String simple = qualified.substring(qualified.lastIndexOf('.') + 1);
                if (!references.contains(simple)) {
                    long line = result.line(imp, trees, new com.sun.source.util.TreePath(getCurrentPath(), imp));
                    result.unusedImports.add(new ImportFinding(line, (isStatic ? "static " : "") + qualified));
                }
            }
            return null;
        }
    }
}
