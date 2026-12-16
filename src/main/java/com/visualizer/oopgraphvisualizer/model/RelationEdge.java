package com.visualizer.oopgraphvisualizer.model;

public class RelationEdge {
    private String from;
    private String to;
    private String relationType; // "EXTENDS", "IMPLEMENTS", "HAS_A", "USES"
    private String detail;

    public RelationEdge(String from, String to, String relationType, String detail) {
        this.from = from;
        this.to = to;
        this.relationType = relationType;
        this.detail = detail;
    }

    public String getFrom() { return from; }
    public String getTo() { return to; }
    public String getRelationType() { return relationType; }
    public String getDetail() { return detail; }
}
