package com.visualizer.oopgraphvisualizer.model;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class MethodDetail {
    private final String name;
    private final String signature;
    private String category; // "RENDER", "GAMEPLAY", "INPUT", "DATA", "GENERAL"
    private String javadoc;
    private String autoSummary;
    private final Set<String> readFields = new LinkedHashSet<>();
    private final Set<String> mutatedFields = new LinkedHashSet<>();
    private final Set<String> calls = new LinkedHashSet<>();
    private final Set<String> calledBy = new LinkedHashSet<>();

    public MethodDetail(String name, String signature) {
        this.name = name;
        this.signature = signature;
        this.category = "GENERAL";
        this.javadoc = "";
        this.autoSummary = "";
    }

    public String getName() { return name; }
    public String getSignature() { return signature; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getJavadoc() { return javadoc; }
    public void setJavadoc(String javadoc) { this.javadoc = javadoc; }

    public String getAutoSummary() { return autoSummary; }
    public void setAutoSummary(String autoSummary) { this.autoSummary = autoSummary; }

    public Set<String> getReadFields() { return readFields; }
    public void addReadField(String field) { this.readFields.add(field); }

    public Set<String> getMutatedFields() { return mutatedFields; }
    public void addMutatedField(String field) { this.mutatedFields.add(field); }

    public Set<String> getCalls() { return calls; }
    public void addCall(String target) { this.calls.add(target); }

    public Set<String> getCalledBy() { return calledBy; }
    public void addCalledBy(String caller) { this.calledBy.add(caller); }

    public List<String> getReadFieldsList() { return new ArrayList<>(readFields); }
    public List<String> getMutatedFieldsList() { return new ArrayList<>(mutatedFields); }
    public List<String> getCallsList() { return new ArrayList<>(calls); }
    public List<String> getCalledByList() { return new ArrayList<>(calledBy); }
}
