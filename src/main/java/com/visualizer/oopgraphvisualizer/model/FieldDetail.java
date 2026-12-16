package com.visualizer.oopgraphvisualizer.model;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public class FieldDetail {
    private final String name;
    private final String signature;
    private String category; // "RENDER", "GAMEPLAY", "INPUT", "DATA", "GENERAL"
    private final Set<String> readers = new LinkedHashSet<>();
    private final Set<String> writers = new LinkedHashSet<>();

    public FieldDetail(String name, String signature) {
        this.name = name;
        this.signature = signature;
        this.category = "GENERAL";
    }

    public String getName() { return name; }
    public String getSignature() { return signature; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public void addReader(String methodName) { this.readers.add(methodName); }
    public void addWriter(String methodName) { this.writers.add(methodName); }

    public List<String> getReadersList() { return new ArrayList<>(readers); }
    public List<String> getWritersList() { return new ArrayList<>(writers); }
}
