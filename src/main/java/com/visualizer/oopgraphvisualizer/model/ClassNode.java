package com.visualizer.oopgraphvisualizer.model;

import java.util.ArrayList;
import java.util.List;

public class ClassNode {
    private String id;
    private String type; // "CLASS", "INTERFACE", "ABSTRACT"
    private List<FieldDetail> fields;
    private List<String> constructors;
    private List<MethodDetail> methods;

    public ClassNode(String id, String type) {
        this.id = id;
        this.type = type;
        this.fields = new ArrayList<>();
        this.constructors = new ArrayList<>();
        this.methods = new ArrayList<>();
    }

    public void addField(FieldDetail fieldDetail) {
        this.fields.add(fieldDetail);
    }

    public void addConstructor(String constructorSignature) {
        this.constructors.add(constructorSignature);
    }

    public void addMethod(MethodDetail methodDetail) {
        this.methods.add(methodDetail);
    }

    public String getId() { return id; }
    public String getType() { return type; }
    public List<FieldDetail> getFields() { return fields; }
    public List<String> getConstructors() { return constructors; }
    public List<MethodDetail> getMethods() { return methods; }
}
