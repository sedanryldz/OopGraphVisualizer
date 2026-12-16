package com.visualizer.oopgraphvisualizer.parser;

import com.github.javaparser.StaticJavaParser;
import com.github.javaparser.ast.CompilationUnit;
import com.github.javaparser.ast.Modifier;
import com.github.javaparser.ast.body.*;
import com.github.javaparser.ast.expr.*;
import com.github.javaparser.ast.nodeTypes.NodeWithModifiers;
import com.github.javaparser.ast.stmt.*;
import com.github.javaparser.ast.type.ClassOrInterfaceType;
import com.visualizer.oopgraphvisualizer.model.ClassNode;
import com.visualizer.oopgraphvisualizer.model.FieldDetail;
import com.visualizer.oopgraphvisualizer.model.MethodDetail;
import com.visualizer.oopgraphvisualizer.model.RelationEdge;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public class ProjectAnalyzer {
    private final Map<String, ClassNode> nodes = new LinkedHashMap<>();
    private final List<RelationEdge> edges = new ArrayList<>();

    private final Map<String, Map<String, String>> classFieldTypes = new HashMap<>();
    private final Map<String, Map<String, FieldDetail>> classFieldDetails = new HashMap<>();

    public void analyzeDirectory(File rootDir) throws IOException {
        nodes.clear();
        edges.clear();
        classFieldTypes.clear();
        classFieldDetails.clear();

        List<CompilationUnit> compilationUnits = new ArrayList<>();

        // 1. Geçiş: Tüm .java dosyalarını ayrıştır ve proje içi sınıf isimlerini topla
        try (Stream<Path> paths = Files.walk(rootDir.toPath())) {
            paths.filter(Files::isRegularFile)
                 .filter(p -> p.toString().endsWith(".java"))
                 .forEach(path -> {
                     try {
                         CompilationUnit cu = StaticJavaParser.parse(path);
                         compilationUnits.add(cu);

                         cu.findAll(ClassOrInterfaceDeclaration.class).forEach(cls -> {
                             String className = cls.getNameAsString();
                             String type = cls.isInterface() ? "INTERFACE"
                                     : (cls.isAbstract() ? "ABSTRACT" : "CLASS");
                             nodes.put(className, new ClassNode(className, type));
                             classFieldTypes.put(className, new HashMap<>());
                             classFieldDetails.put(className, new LinkedHashMap<>());
                         });
                     } catch (Exception e) {
                         System.err.println("Ayrıştırma hatası (" + path.getFileName() + "): " + e.getMessage());
                     }
                 });
        }

        Set<String> knownClasses = nodes.keySet();

        // 2. Geçiş: Alanlar (Fields), Kurucu Metotlar ve OOP Yapısal Bağları
        for (CompilationUnit cu : compilationUnits) {
            cu.findAll(ClassOrInterfaceDeclaration.class).forEach(cls -> {
                String currentClass = cls.getNameAsString();
                ClassNode currentNode = nodes.get(currentClass);
                Map<String, String> fieldTypeMap = classFieldTypes.get(currentClass);
                Map<String, FieldDetail> fieldDetailMap = classFieldDetails.get(currentClass);

                // Kalıtım (extends)
                cls.getExtendedTypes().forEach(ext -> {
                    String target = ext.getNameAsString();
                    if (knownClasses.contains(target)) {
                        addUniqueEdge(currentClass, target, "EXTENDS", "extends");
                    }
                });

                // Arayüz Uygulama (implements)
                cls.getImplementedTypes().forEach(impl -> {
                    String target = impl.getNameAsString();
                    if (knownClasses.contains(target)) {
                        addUniqueEdge(currentClass, target, "IMPLEMENTS", "implements");
                    }
                });

                // Sınıf Değişkenleri (FieldDetail oluştur ve kategorize et)
                for (FieldDeclaration field : cls.getFields()) {
                    String visibility = getVisibilitySymbol(field);
                    String staticPrefix = field.isStatic() ? "static " : "";

                    for (VariableDeclarator var : field.getVariables()) {
                        String varName = var.getNameAsString();
                        String varType = var.getTypeAsString();
                        String sig = visibility + " " + staticPrefix + varName + " : " + varType;

                        FieldDetail fd = new FieldDetail(varName, sig);
                        fd.setCategory(detectFieldCategory(varName, varType));

                        currentNode.addField(fd);
                        fieldDetailMap.put(varName, fd);

                        field.findAll(ClassOrInterfaceType.class).forEach(t -> {
                            if (knownClasses.contains(t.getNameAsString())) {
                                fieldTypeMap.put(varName, t.getNameAsString());
                            }
                        });
                    }

                    String fieldNames = field.getVariables().stream()
                            .map(VariableDeclarator::getNameAsString)
                            .collect(Collectors.joining(", "));

                    field.findAll(ClassOrInterfaceType.class).forEach(type -> {
                        String target = type.getNameAsString();
                        if (knownClasses.contains(target) && !target.equals(currentClass)) {
                            addUniqueEdge(currentClass, target, "HAS_A", "field: " + fieldNames);
                        }
                    });
                }

                // Kurucu Metotlar
                for (ConstructorDeclaration ctor : cls.getConstructors()) {
                    String visibility = getVisibilitySymbol(ctor);
                    String params = ctor.getParameters().stream()
                            .map(p -> p.getTypeAsString() + " " + p.getNameAsString())
                            .collect(Collectors.joining(", "));
                    currentNode.addConstructor(visibility + " " + ctor.getNameAsString() + "(" + params + ")");
                }

                // Nesne Oluşturma ve Statik Erişimler (Graf kenarları için)
                cls.findAll(ObjectCreationExpr.class).forEach(objCreate -> {
                    String target = objCreate.getType().getNameAsString();
                    if (knownClasses.contains(target) && !target.equals(currentClass)) {
                        addUniqueEdge(currentClass, target, "USES", "new " + target + "()");
                    }
                });

                cls.findAll(FieldAccessExpr.class).forEach(access -> {
                    String target = access.getScope().toString();
                    if (knownClasses.contains(target) && !target.equals(currentClass)) {
                        addUniqueEdge(currentClass, target, "USES", "reads " + target + "." + access.getNameAsString());
                    }
                });
            });
        }

        // 3. Geçiş: Metot Gövdeleri, Değişken Okuma/Yazma, Mekanik Kategorisi ve Rol Analizi
        for (CompilationUnit cu : compilationUnits) {
            cu.findAll(ClassOrInterfaceDeclaration.class).forEach(cls -> {
                String currentClass = cls.getNameAsString();
                ClassNode currentNode = nodes.get(currentClass);
                Map<String, String> fieldTypeMap = classFieldTypes.get(currentClass);
                Map<String, FieldDetail> fieldDetailMap = classFieldDetails.get(currentClass);
                Set<String> allFieldsInClass = fieldDetailMap.keySet();

                for (MethodDeclaration method : cls.getMethods()) {
                    String visibility = getVisibilitySymbol(method);
                    String methodName = method.getNameAsString();
                    String returnType = method.getTypeAsString();
                    String params = method.getParameters().stream()
                            .map(p -> p.getTypeAsString() + " " + p.getNameAsString())
                            .collect(Collectors.joining(", "));
                    String signature = visibility + " " + methodName + "(" + params + ") : " + returnType;

                    MethodDetail detail = new MethodDetail(methodName, signature);

                    // Javadoc veya üst yorumu oku
                    method.getComment().ifPresent(comment -> {
                        String cleaned = comment.getContent()
                                .replaceAll("(?m)^\\s*\\*+\\s?", "")
                                .replace("@rol:", "")
                                .trim();
                        detail.setJavadoc(cleaned);
                    });

                    // Yerel değişken ve parametre tiplerini topla (gölgeleme kontrolü için isimleri de tut)
                    Set<String> localAndParamNames = new HashSet<>();
                    Map<String, String> localVarTypes = new HashMap<>(fieldTypeMap);

                    method.getParameters().forEach(param -> {
                        localAndParamNames.add(param.getNameAsString());
                        param.findAll(ClassOrInterfaceType.class).forEach(type -> {
                            String target = type.getNameAsString();
                            if (knownClasses.contains(target)) {
                                localVarTypes.put(param.getNameAsString(), target);
                                if (!target.equals(currentClass)) {
                                    addUniqueEdge(currentClass, target, "USES", "param in " + methodName + "()");
                                }
                            }
                        });
                    });

                    method.findAll(VariableDeclarator.class).forEach(v -> {
                        localAndParamNames.add(v.getNameAsString());
                        v.findAll(ClassOrInterfaceType.class).forEach(t -> {
                            if (knownClasses.contains(t.getNameAsString())) {
                                localVarTypes.put(v.getNameAsString(), t.getNameAsString());
                            }
                        });
                    });

                    // A) Değiştirilen sınıf alanları (Writers -> AssignExpr ve UnaryExpr ++/--)
                    method.findAll(AssignExpr.class).forEach(assign -> {
                        String fieldName = extractClassFieldName(assign.getTarget(), allFieldsInClass, localAndParamNames);
                        if (fieldName != null) {
                            detail.addMutatedField(fieldName);
                            fieldDetailMap.get(fieldName).addWriter(methodName + "()");
                        }
                    });

                    method.findAll(UnaryExpr.class).forEach(unary -> {
                        if (unary.getOperator() == UnaryExpr.Operator.POSTFIX_INCREMENT
                                || unary.getOperator() == UnaryExpr.Operator.PREFIX_INCREMENT
                                || unary.getOperator() == UnaryExpr.Operator.POSTFIX_DECREMENT
                                || unary.getOperator() == UnaryExpr.Operator.PREFIX_DECREMENT) {
                            String fieldName = extractClassFieldName(unary.getExpression(), allFieldsInClass, localAndParamNames);
                            if (fieldName != null) {
                                detail.addMutatedField(fieldName);
                                fieldDetailMap.get(fieldName).addWriter(methodName + "()");
                            }
                        }
                    });

                    // B) Okunan sınıf alanları (Readers -> NameExpr ve this.field)
                    method.findAll(FieldAccessExpr.class).forEach(fa -> {
                        if (fa.getScope() instanceof ThisExpr) {
                            String fName = fa.getNameAsString();
                            if (allFieldsInClass.contains(fName) && !detail.getMutatedFields().contains(fName)) {
                                detail.addReadField(fName);
                                fieldDetailMap.get(fName).addReader(methodName + "()");
                            }
                        }
                    });

                    method.findAll(NameExpr.class).forEach(ne -> {
                        String fName = ne.getNameAsString();
                        if (allFieldsInClass.contains(fName) && !localAndParamNames.contains(fName)) {
                            if (!detail.getMutatedFields().contains(fName)) {
                                detail.addReadField(fName);
                                fieldDetailMap.get(fName).addReader(methodName + "()");
                            }
                        }
                    });

                    // C) Metot içi çağrılar (Outgoing Calls)
                    method.findAll(MethodCallExpr.class).forEach(call -> {
                        String calledMethodName = call.getNameAsString();
                        if (call.getScope().isPresent()) {
                            String scopeStr = call.getScope().get().toString();
                            if (knownClasses.contains(scopeStr)) {
                                detail.addCall(scopeStr + "." + calledMethodName + "()");
                                if (!scopeStr.equals(currentClass)) {
                                    addUniqueEdge(currentClass, scopeStr, "USES", "calls " + calledMethodName + "()");
                                }
                            } else if (localVarTypes.containsKey(scopeStr)) {
                                String targetClass = localVarTypes.get(scopeStr);
                                detail.addCall(targetClass + "." + calledMethodName + "()");
                                if (!targetClass.equals(currentClass)) {
                                    addUniqueEdge(currentClass, targetClass, "USES", "calls " + calledMethodName + "()");
                                }
                            }
                        } else {
                            detail.addCall("this." + calledMethodName + "()");
                        }
                    });

                    // D) Mekanik Kategorisi ve Otomatik Rol Özeti
                    detail.setCategory(detectMethodCategory(method, detail));
                    detail.setAutoSummary(generateRoleSummary(method, currentClass, detail));

                    currentNode.addMethod(detail);
                }
            });
        }

        // 4. Geçiş: Tersine Çağrı İndeksi (Called By)
        for (ClassNode node : nodes.values()) {
            for (MethodDetail callerMethod : node.getMethods()) {
                String callerLabel = node.getId() + "." + callerMethod.getName() + "()";
                for (String callTarget : callerMethod.getCalls()) {
                    String[] parts = callTarget.replace("()", "").split("\\.");
                    if (parts.length == 2) {
                        String targetClass = parts[0].equals("this") ? node.getId() : parts[0];
                        String targetMethod = parts[1];

                        ClassNode targetNode = nodes.get(targetClass);
                        if (targetNode != null) {
                            for (MethodDetail m : targetNode.getMethods()) {
                                if (m.getName().equals(targetMethod)) {
                                    m.addCalledBy(callerLabel);
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private String extractClassFieldName(Expression expr, Set<String> allFields, Set<String> localVars) {
        if (expr instanceof FieldAccessExpr fa && fa.getScope() instanceof ThisExpr) {
            String name = fa.getNameAsString();
            return allFields.contains(name) ? name : null;
        }
        if (expr instanceof NameExpr ne) {
            String name = ne.getNameAsString();
            if (allFields.contains(name) && !localVars.contains(name)) {
                return name;
            }
        }
        return null;
    }

    private String detectFieldCategory(String name, String type) {
        String lowerName = name.toLowerCase();
        String lowerType = type.toLowerCase();

        if (lowerType.contains("timer") || lowerType.contains("color") || lowerType.contains("font")
                || lowerType.contains("image") || lowerType.contains("particle") || lowerType.contains("renderer")
                || lowerName.contains("anim") || lowerName.contains("alpha") || lowerName.contains("angle")
                || lowerName.contains("shake") || lowerName.contains("glow") || lowerName.contains("beam")
                || lowerName.contains("frame") || lowerName.contains("pulse")) {
            return "RENDER";
        }
        if (lowerType.contains("database") || lowerType.contains("sound") || lowerType.contains("clip")
                || lowerType.contains("stats") || lowerType.contains("score")
                || lowerName.contains("score") || lowerName.contains("sound") || lowerName.contains("db")) {
            return "DATA";
        }
        if (lowerName.contains("key") || lowerName.contains("mouse") || lowerName.contains("selected")
                || lowerName.contains("input") || lowerName.contains("cursor") || lowerName.contains("button")) {
            return "INPUT";
        }
        if (lowerName.contains("grid") || lowerName.contains("ship") || lowerName.contains("block")
                || lowerName.contains("planet") || lowerName.contains("speed") || lowerName.contains("velocity")
                || lowerName.contains("paused") || lowerName.contains("mission") || lowerName.contains("energy")
                || lowerName.contains("health") || lowerName.contains("level")) {
            return "GAMEPLAY";
        }
        return "GENERAL";
    }

    private String detectMethodCategory(MethodDeclaration method, MethodDetail detail) {
        String name = method.getNameAsString().toLowerCase();
        String params = method.getParameters().toString().toLowerCase();
        String bodyText = method.getBody().map(Object::toString).orElse("").toLowerCase();

        // 1. Çizim & Animasyon
        if (params.contains("graphics") || name.startsWith("paint") || name.startsWith("draw")
                || name.startsWith("render") || name.contains("anim") || name.contains("particle")
                || name.contains("glow") || name.contains("shake") || bodyText.contains("repaint()")
                || bodyText.contains("drawimage") || bodyText.contains("fillrect") || bodyText.contains("filloval")) {
            return "RENDER";
        }

        // 2. Kullanıcı Girişi & Kontrol
        if (params.contains("keyevent") || params.contains("mouseevent") || params.contains("actionevent")
                || name.startsWith("key") || name.startsWith("mouse") || name.contains("click")
                || name.contains("input") || name.contains("handle") || name.contains("cycle")
                || name.contains("toggle") || name.contains("select")) {
            return "INPUT";
        }

        // 3. Veri, Skor & Ses
        if (name.contains("score") || name.contains("save") || name.contains("load")
                || name.contains("sound") || name.contains("audio") || name.contains("clip")
                || name.contains("alarm") || name.contains("database") || name.contains("stats")
                || detail.getCalls().stream().anyMatch(c -> c.contains("Database") || c.contains("Sound") || c.contains("Stats"))) {
            return "DATA";
        }

        // 4. Oyun Döngüsü, Fizik & Mekanik
        if (name.equals("update") || name.startsWith("update") || name.startsWith("tick")
                || name.contains("move") || name.contains("spawn") || name.contains("destroy")
                || name.contains("collid") || name.contains("check") || name.contains("mission")
                || name.contains("board") || name.contains("grid") || name.contains("penalty")
                || name.contains("gravity") || name.contains("beam")) {
            return "GAMEPLAY";
        }

        return "GENERAL";
    }

    private String generateRoleSummary(MethodDeclaration method, String className, MethodDetail detail) {
        String name = method.getNameAsString();
        String retType = method.getTypeAsString();
        List<String> parts = new ArrayList<>();

        if (name.startsWith("get") && method.getParameters().isEmpty() && !retType.equals("void")) {
            parts.add(className + " sınıfından " + retType + " tipinde veri okur ve döndürür.");
        } else if (name.startsWith("is") && method.getParameters().isEmpty() && retType.equals("boolean")) {
            parts.add(className + " nesnesinin durum kontrolünü (true/false) sağlar.");
        } else if (name.startsWith("set") && method.getParameters().size() == 1) {
            parts.add("Dışarıdan gelen parametre ile sınıf özelliğini günceller.");
        } else if (name.equals("main")) {
            parts.add("Uygulamanın başlangıç noktasıdır; ana bileşenleri başlatır.");
        } else {
            switch (detail.getCategory()) {
                case "RENDER" -> parts.add("Ekran çizimi ve görsel animasyon akışını yürütür.");
                case "INPUT" -> parts.add("Kullanıcı etkileşimini (klavye/fare/buton) işleyip mekaniğe aktarır.");
                case "DATA" -> parts.add("Skor, kalıcı veri veya ses efektleri yönetimini gerçekleştirir.");
                case "GAMEPLAY" -> parts.add("Oyun döngüsü, nesne hareketleri ve temel oyun kurallarını işletir.");
                default -> {
                    if (!retType.equals("void")) {
                        parts.add("İşlem sonucunda " + retType + " tipinde sonuç üretir.");
                    } else {
                        parts.add(className + " sınıfı içinde yardımcı görev yürütür.");
                    }
                }
            }
        }

        if (!detail.getMutatedFields().isEmpty()) {
            parts.add("Değiştirdiği alanlar: " + String.join(", ", detail.getMutatedFields()) + ".");
        }

        boolean hasLoop = !method.findAll(ForStmt.class).isEmpty()
                || !method.findAll(ForEachStmt.class).isEmpty()
                || !method.findAll(WhileStmt.class).isEmpty();
        boolean hasCondition = !method.findAll(IfStmt.class).isEmpty()
                || !method.findAll(SwitchStmt.class).isEmpty();

        if (hasLoop && hasCondition) {
            parts.add("Döngü taraması ve koşullu karar kontrolleri içerir.");
        } else if (hasLoop) {
            parts.add("Koleksiyon/döngü üzerinde toplu işlem yapar.");
        } else if (hasCondition) {
            parts.add("Koşullu kontrollerle akışı yönlendirir.");
        }

        List<String> externalCalls = detail.getCalls().stream()
                .filter(c -> !c.startsWith("this."))
                .collect(Collectors.toList());
        if (!externalCalls.isEmpty()) {
            parts.add("Tetiklediği dış metotlar: " + String.join(", ", externalCalls) + ".");
        }

        return String.join(" ", parts);
    }

    private void addUniqueEdge(String from, String to, String type, String detail) {
        if (type.equals("USES")) {
            boolean hasStrongerRelation = edges.stream().anyMatch(e ->
                    e.getFrom().equals(from) && e.getTo().equals(to) &&
                    (e.getRelationType().equals("HAS_A") ||
                     e.getRelationType().equals("EXTENDS") ||
                     e.getRelationType().equals("IMPLEMENTS")));
            if (hasStrongerRelation) {
                return;
            }
        }

        boolean exists = edges.stream().anyMatch(e ->
                e.getFrom().equals(from) && e.getTo().equals(to) && e.getRelationType().equals(type));
        if (!exists) {
            edges.add(new RelationEdge(from, to, type, detail));
        }
    }

    private String getVisibilitySymbol(NodeWithModifiers<?> node) {
        if (node.hasModifier(Modifier.Keyword.PUBLIC)) return "+";
        if (node.hasModifier(Modifier.Keyword.PRIVATE)) return "-";
        if (node.hasModifier(Modifier.Keyword.PROTECTED)) return "#";
        return "~";
    }

    public Collection<ClassNode> getNodes() { return nodes.values(); }
    public List<RelationEdge> getEdges() { return edges; }
}
