package com.huake.erp.i18n;

import com.github.javaparser.ParserConfiguration;
import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.body.ClassOrInterfaceDeclaration;
import com.github.javaparser.ast.body.FieldDeclaration;
import com.github.javaparser.ast.expr.Expression;
import com.github.javaparser.ast.expr.MemberValuePair;
import com.github.javaparser.ast.expr.NormalAnnotationExpr;
import com.github.javaparser.printer.lexicalpreservation.LexicalPreservingPrinter;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Properties;
import java.util.Set;

/**
 * 校验注解 message 替换工具：
 * - 遍历 Maven 多模块
 * - 扫描指定包路径
 * - 将 @NotNull(message="xxx") 改成 {NotNull.ClassName.fieldName}
 * - 生成校验文案草稿
 */
public class ValidationMessageRewriter {

    static {
        // 设置 Java 版本为 17
        ParserConfiguration configuration = new ParserConfiguration();
        configuration.setLanguageLevel(ParserConfiguration.LanguageLevel.JAVA_17);
        StaticJavaParser.setConfiguration(configuration);
    }

    // 需要处理的校验注解
    private static final Set<String> VALIDATION_ANNOTATIONS = new HashSet<>(
            Arrays.asList("NotNull", "NotBlank", "NotEmpty", "Size", "Email", "Pattern", "Min", "Max", "Length", "Range"));

    private static final Properties messages = new Properties();

    public static void main(String[] args) throws Exception {
        String rootPath = System.getProperty("user.dir");
        // 需要扫描的包名
        String basePackage = "com.huake.erp";
        // 输出文件
        String outputFile = "validation.draft.properties";
        processAllModules(new File(rootPath), basePackage);
        try (Writer writer = new OutputStreamWriter(new FileOutputStream(outputFile), StandardCharsets.UTF_8)) {
            messages.store(writer, "Generated validation messages");
        }
        System.out.println("✅ 校验注解批量替换完成，同时生成了 " + outputFile);
    }

    /**
     * 递归扫描所有模块
     */
    private static void processAllModules(File moduleRoot, String basePackage) throws Exception {
        if (!moduleRoot.isDirectory()) {
            return;
        }
        File pomFile = new File(moduleRoot, "pom.xml");
        if (pomFile.exists()) {
            System.out.println("➡️ 扫描模块：" + moduleRoot.getAbsolutePath());
            // 包路径转目录路径
            String pkgPath = basePackage.replace(".", File.separator);
            File srcMain = new File(moduleRoot, "src/main/java/" + pkgPath);
            File srcTest = new File(moduleRoot, "src/test/java/" + pkgPath);
            if (srcMain.exists()) {
                processDir(srcMain);
            }
            if (srcTest.exists()) {
                processDir(srcTest);
            }
        }
        // 递归扫描子目录（支持 base-model / user-model 这种多层 module）
        for (File child : Objects.requireNonNull(moduleRoot.listFiles())) {
            if (child.isDirectory() && !child.getName().equals("target")) {
                processAllModules(child, basePackage);
            }
        }
    }

    /**
     * 递归扫描目录
     */
    private static void processDir(File dir) throws Exception {
        for (File file : Objects.requireNonNull(dir.listFiles())) {
            if (file.isDirectory()) {
                processDir(file);
            } else if (file.getName().endsWith(".java")) {
                processFile(file);
            }
        }
    }

    /**
     * 处理单个 Java 文件
     */
    private static void processFile(File file) throws Exception {
        CompilationUnit cu;
        try (FileInputStream in = new FileInputStream(file)) {
            cu = LexicalPreservingPrinter.setup(StaticJavaParser.parse(in));
        }
        // 标记是否修改
        boolean[] modified = {false};
        cu.findAll(ClassOrInterfaceDeclaration.class).forEach(clazz -> {
            String className = clazz.getNameAsString();
            clazz.findAll(FieldDeclaration.class).forEach(field -> {
                String fieldName = field.getVariable(0).getNameAsString();
                field.getAnnotations().forEach(annotation -> {
                    String annoName = annotation.getNameAsString();
                    if (VALIDATION_ANNOTATIONS.contains(annoName) && annotation.isNormalAnnotationExpr()) {
                        NormalAnnotationExpr normalAnno = annotation.asNormalAnnotationExpr();
                        Optional<MemberValuePair> messagePair = normalAnno.getPairs().stream().filter(p -> p.getNameAsString().equals("message")).findFirst();
                        String i18nKey = String.format("%s.%s.%s", annoName, className, fieldName);
                        String originalMessage = "请填写合适的提示信息";
                        if (messagePair.isPresent()) {
                            // 提取原始 message
                            Expression valueExpr = messagePair.get().getValue();
                            if (valueExpr.isStringLiteralExpr()) {
                                originalMessage = valueExpr.asStringLiteralExpr().asString();
                            }
                            // 修改已有 message -> {key}

                            System.out.println("修改校验注解 message ：" + i18nKey);
                            messagePair.get().setValue(StaticJavaParser.parseExpression("\"{" + i18nKey + "}\""));
                        } else {
                            // 没有 message 属性时新增
                            System.out.println("新增校验注解 message ：" + i18nKey);
                            normalAnno.addPair("message", "\"{" + i18nKey + "}\"");
                        }
                        // 保存到 messages.properties
                        messages.put(i18nKey, originalMessage);
                        modified[0] = true; // 标记文件已修改
                    }
                });
            });
        });
        // 覆盖写回文件（解开注释即可修改源码）
        if (modified[0]) {
//            try (Writer writer = new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8)) {
//                // writer.write(cu.toString()); 会修改代码格式、注释等
//                // 保留注释等格式
//                writer.write(LexicalPreservingPrinter.print(cu));
//            }
        }
    }
}
