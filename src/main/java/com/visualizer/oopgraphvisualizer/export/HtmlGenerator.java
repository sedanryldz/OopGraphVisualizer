package com.visualizer.oopgraphvisualizer.export;

import com.visualizer.oopgraphvisualizer.model.ClassNode;
import com.visualizer.oopgraphvisualizer.model.FieldDetail;
import com.visualizer.oopgraphvisualizer.model.MethodDetail;
import com.visualizer.oopgraphvisualizer.model.RelationEdge;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Collection;
import java.util.List;

public class HtmlGenerator {

    private static final String VIS_CDN_URL = "https://unpkg.com/vis-network/standalone/umd/vis-network.min.js";
    private static final File LOCAL_JS_CACHE = new File("vis-network.min.js");

    public File generateHtml(Collection<ClassNode> nodes, List<RelationEdge> edges, File outputFile) throws IOException {
        String jsonData = buildJson(nodes, edges);
        String visScriptTag = resolveVisScriptTag();

        String htmlContent = getHtmlTemplate()
                .replace("__VIS_SCRIPT_PLACEHOLDER__", visScriptTag)
                .replace("__GRAPH_DATA_PLACEHOLDER__", jsonData);

        Files.writeString(outputFile.toPath(), htmlContent, StandardCharsets.UTF_8);
        return outputFile;
    }

    private String resolveVisScriptTag() {
        try {
            if (!LOCAL_JS_CACHE.exists()) {
                System.out.println("vis-network kütüphanesi offline kullanım için indiriliyor...");
                try (InputStream in = URI.create(VIS_CDN_URL).toURL().openStream()) {
                    byte[] jsBytes = in.readAllBytes();
                    Files.write(LOCAL_JS_CACHE.toPath(), jsBytes);
                }
            }
            String jsCode = Files.readString(LOCAL_JS_CACHE.toPath(), StandardCharsets.UTF_8);
            return "<script>\n" + jsCode + "\n</script>";
        } catch (Exception e) {
            System.err.println("Offline kütüphane indirilemedi, CDN kullanılacak: " + e.getMessage());
            return "<script type=\"text/javascript\" src=\"" + VIS_CDN_URL + "\"></script>";
        }
    }

    private String buildJson(Collection<ClassNode> nodes, List<RelationEdge> edges) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\n  \"nodes\": [\n");

        int i = 0;
        for (ClassNode node : nodes) {
            sb.append("    {");
            sb.append("\"id\": \"").append(escapeJson(node.getId())).append("\", ");
            sb.append("\"label\": \"").append(escapeJson(node.getId())).append("\", ");
            sb.append("\"type\": \"").append(escapeJson(node.getType())).append("\", ");

            // Fields JSON
            sb.append("\"fields\": [");
            List<FieldDetail> fields = node.getFields();
            for (int f = 0; f < fields.size(); f++) {
                FieldDetail fd = fields.get(f);
                sb.append("{");
                sb.append("\"name\": \"").append(escapeJson(fd.getName())).append("\", ");
                sb.append("\"signature\": \"").append(escapeJson(fd.getSignature())).append("\", ");
                sb.append("\"category\": \"").append(escapeJson(fd.getCategory())).append("\", ");
                sb.append("\"readers\": ").append(toJsonArray(fd.getReadersList())).append(", ");
                sb.append("\"writers\": ").append(toJsonArray(fd.getWritersList()));
                sb.append("}");
                if (f < fields.size() - 1) sb.append(", ");
            }
            sb.append("], ");

            // Constructors JSON
            sb.append("\"constructors\": ").append(toJsonArray(node.getConstructors())).append(", ");

            // Methods JSON
            sb.append("\"methods\": [");
            List<MethodDetail> methods = node.getMethods();
            for (int m = 0; m < methods.size(); m++) {
                MethodDetail md = methods.get(m);
                sb.append("{");
                sb.append("\"name\": \"").append(escapeJson(md.getName())).append("\", ");
                sb.append("\"signature\": \"").append(escapeJson(md.getSignature())).append("\", ");
                sb.append("\"category\": \"").append(escapeJson(md.getCategory())).append("\", ");
                sb.append("\"javadoc\": \"").append(escapeJson(md.getJavadoc())).append("\", ");
                sb.append("\"autoSummary\": \"").append(escapeJson(md.getAutoSummary())).append("\", ");
                sb.append("\"readFields\": ").append(toJsonArray(md.getReadFieldsList())).append(", ");
                sb.append("\"mutatedFields\": ").append(toJsonArray(md.getMutatedFieldsList())).append(", ");
                sb.append("\"calls\": ").append(toJsonArray(md.getCallsList())).append(", ");
                sb.append("\"calledBy\": ").append(toJsonArray(md.getCalledByList()));
                sb.append("}");
                if (m < methods.size() - 1) sb.append(", ");
            }
            sb.append("]}");
            if (i < nodes.size() - 1) sb.append(",");
            sb.append("\n");
            i++;
        }

        sb.append("  ],\n  \"edges\": [\n");
        for (int e = 0; e < edges.size(); e++) {
            RelationEdge edge = edges.get(e);
            sb.append("    {");
            sb.append("\"from\": \"").append(escapeJson(edge.getFrom())).append("\", ");
            sb.append("\"to\": \"").append(escapeJson(edge.getTo())).append("\", ");
            sb.append("\"relationType\": \"").append(escapeJson(edge.getRelationType())).append("\", ");
            sb.append("\"detail\": \"").append(escapeJson(edge.getDetail())).append("\"");
            sb.append("}");
            if (e < edges.size() - 1) sb.append(",");
            sb.append("\n");
        }
        sb.append("  ]\n}");
        return sb.toString();
    }

    private String toJsonArray(List<String> items) {
        StringBuilder arr = new StringBuilder("[");
        for (int idx = 0; idx < items.size(); idx++) {
            arr.append("\"").append(escapeJson(items.get(idx))).append("\"");
            if (idx < items.size() - 1) arr.append(", ");
        }
        arr.append("]");
        return arr.toString();
    }

    private String escapeJson(String text) {
        if (text == null) return "";
        return text.replace("\\", "\\\\")
                   .replace("\"", "\\\"")
                   .replace("\n", "\\n")
                   .replace("\r", "");
    }

    private String getHtmlTemplate() {
        return """
<!DOCTYPE html>
<html lang="tr">
<head>
    <meta charset="UTF-8">
    <title>OOP Proje İlişki ve Mekanik Haritası</title>
    __VIS_SCRIPT_PLACEHOLDER__
    <style>
        * { box-sizing: border-box; margin: 0; padding: 0; font-family: 'Segoe UI', Tahoma, Geneva, Verdana, sans-serif; }
        body { display: flex; height: 100vh; background-color: #0f172a; color: #f8fafc; overflow: hidden; }
        #graph-container { flex: 1; position: relative; height: 100%; }
        #network { width: 100%; height: 100%; }
        
        /* Üst Kontrol, Filtre ve Arama Çubuğu */
        #toolbar {
            position: absolute; top: 16px; left: 16px; right: 16px; z-index: 10;
            background: rgba(30, 41, 59, 0.94); backdrop-filter: blur(8px);
            padding: 10px 14px; border-radius: 10px; border: 1px solid #334155;
            display: flex; gap: 10px; align-items: center; flex-wrap: wrap;
        }
        .badge { display: flex; align-items: center; gap: 5px; font-size: 12px; font-weight: 600; }
        .filter-label {
            display: flex; align-items: center; gap: 5px; font-size: 12px; font-weight: 600;
            cursor: pointer; padding: 4px 8px; border-radius: 6px; background: #0f172a; border: 1px solid #334155;
            user-select: none;
        }
        .filter-label:hover { border-color: #64748b; }
        .dot { width: 10px; height: 10px; border-radius: 3px; }
        .line-sample { width: 16px; height: 3px; }
        button {
            background: #3b82f6; color: white; border: none; padding: 6px 12px;
            border-radius: 6px; cursor: pointer; font-size: 12px; font-weight: 600;
        }
        button:hover { background: #2563eb; }

        /* Global Metot Arama Kutusu */
        .search-wrapper { position: relative; margin-left: auto; min-width: 260px; }
        #method-search {
            width: 100%; padding: 6px 10px; border-radius: 6px; border: 1px solid #475569;
            background: #0f172a; color: #f8fafc; font-size: 12.5px; outline: none;
        }
        #method-search:focus { border-color: #38bdf8; }
        #search-results {
            position: absolute; top: 36px; left: 0; right: 0; background: #1e293b;
            border: 1px solid #475569; border-radius: 8px; max-height: 280px; overflow-y: auto;
            display: none; z-index: 50; box-shadow: 0 10px 25px rgba(0,0,0,0.5);
        }
        .search-item {
            padding: 8px 10px; cursor: pointer; border-bottom: 1px solid #334155; font-size: 12px;
        }
        .search-item:hover { background: #334155; }
        .search-item strong { color: #38bdf8; display: block; font-family: 'Consolas', monospace; }
        .search-item span { color: #94a3b8; font-size: 11px; }

        /* Sağ Detay Paneli */
        #sidebar {
            width: 470px; background: #1e293b; border-left: 1px solid #334155;
            padding: 18px; overflow-y: auto; display: flex; flex-direction: column; gap: 14px;
        }
        #sidebar h2 { font-size: 20px; color: #38bdf8; word-break: break-word; }
        .type-tag {
            display: inline-block; padding: 3px 8px; border-radius: 4px;
            font-size: 11px; font-weight: bold; background: #334155; color: #e2e8f0;
        }
        .section-title {
            font-size: 11.5px; text-transform: uppercase; letter-spacing: 0.05em;
            color: #94a3b8; border-bottom: 1px solid #334155; padding-bottom: 5px; margin-bottom: 8px;
            display: flex; justify-content: space-between; align-items: center;
        }

        /* Mekanik Filtre Sekmeleri */
        #mechanic-tabs {
            display: flex; gap: 5px; flex-wrap: wrap; background: #0f172a;
            padding: 6px; border-radius: 8px; border: 1px solid #334155;
        }
        .mech-tab {
            background: transparent; color: #94a3b8; border: 1px solid transparent;
            padding: 4px 8px; border-radius: 5px; font-size: 11.5px; cursor: pointer; font-weight: 600;
        }
        .mech-tab:hover { color: #f8fafc; background: #1e293b; }
        .mech-tab.active { background: #2563eb; color: #ffffff; }

        ul { list-style: none; display: flex; flex-direction: column; gap: 6px; }
        li.simple-item {
            background: #0f172a; padding: 7px 10px; border-radius: 6px;
            font-family: 'Consolas', monospace; font-size: 12px; border-left: 3px solid #3b82f6;
            word-break: break-word;
        }
        .rel-item { border-left-color: #10b981 !important; font-family: 'Segoe UI', sans-serif !important; font-size: 12.5px !important; }
        .ctor-item { border-left-color: #a855f7 !important; }
        .empty-msg { color: #64748b; font-size: 12px; font-style: italic; padding: 3px 0; }

        /* Tıklanabilir Değişken (Field) Kartı */
        .field-card {
            background: #0f172a; padding: 7px 10px; border-radius: 6px;
            font-family: 'Consolas', monospace; font-size: 12px; border-left: 3px solid #eab308;
            cursor: pointer; display: flex; justify-content: space-between; align-items: center; gap: 6px;
            transition: all 0.15s;
        }
        .field-card:hover { background: #162032; }
        .field-card.selected-field {
            background: #1e293b; border: 1px solid #eab308; border-left-width: 4px;
            box-shadow: 0 0 0 1px rgba(234, 179, 8, 0.3);
        }
        #field-trace-banner {
            display: none; background: rgba(234, 179, 8, 0.12); border: 1px solid rgba(234, 179, 8, 0.4);
            padding: 8px 10px; border-radius: 6px; font-size: 12px; color: #fef08a;
            justify-content: space-between; align-items: center;
        }

        /* Kategori Rozetleri */
        .cat-badge {
            font-family: 'Segoe UI', sans-serif; font-size: 10px; font-weight: 700;
            padding: 2px 6px; border-radius: 4px; white-space: nowrap;
        }
        .cat-RENDER   { background: rgba(236, 72, 153, 0.2); color: #f472b6; border: 1px solid rgba(236, 72, 153, 0.4); }
        .cat-GAMEPLAY { background: rgba(16, 185, 129, 0.2); color: #34d399; border: 1px solid rgba(16, 185, 129, 0.4); }
        .cat-INPUT    { background: rgba(245, 158, 11, 0.2); color: #fbbf24; border: 1px solid rgba(245, 158, 11, 0.4); }
        .cat-DATA     { background: rgba(139, 92, 246, 0.2); color: #a78bfa; border: 1px solid rgba(139, 92, 246, 0.4); }
        .cat-GENERAL  { background: rgba(100, 116, 139, 0.2); color: #94a3b8; border: 1px solid rgba(100, 116, 139, 0.4); }

        /* Etkileşimli Metot Akordeon Kartı */
        .method-card {
            background: #0f172a; border-radius: 7px; border: 1px solid #334155;
            border-left: 3px solid #38bdf8; overflow: hidden; transition: opacity 0.2s, border-color 0.2s;
        }
        .method-card.active { border-color: #38bdf8; box-shadow: 0 0 0 1px #38bdf8; }
        .method-card.dimmed { opacity: 0.32; }
        .method-card.highlight-writer { border-left: 4px solid #f97316; background: rgba(249, 115, 22, 0.08); }
        .method-card.highlight-reader { border-left: 4px solid #38bdf8; background: rgba(56, 189, 248, 0.08); }

        .method-header {
            padding: 8px 10px; font-family: 'Consolas', monospace; font-size: 12px;
            cursor: pointer; display: flex; justify-content: space-between; align-items: center; gap: 6px;
        }
        .method-header:hover { background: #162032; }
        .method-sig-text { word-break: break-word; flex: 1; }
        .method-body {
            display: none; padding: 10px; background: #0b1120; border-top: 1px solid #1e293b;
            font-size: 12px; line-height: 1.5; color: #e2e8f0;
        }
        .method-card.active .method-body { display: block; }
        .role-box {
            background: rgba(56, 189, 248, 0.1); border-left: 2px solid #38bdf8;
            padding: 6px 8px; border-radius: 4px; margin-bottom: 8px; color: #e0f2fe;
        }
        .doc-box {
            background: rgba(168, 85, 247, 0.12); border-left: 2px solid #c084fc;
            padding: 6px 8px; border-radius: 4px; margin-bottom: 8px; color: #f3e8ff;
        }
        .call-tree-box {
            background: #0f172a; border: 1px solid #1e293b; padding: 7px 9px;
            border-radius: 5px; margin-top: 6px; font-family: 'Consolas', monospace; font-size: 11.5px;
        }
        .tree-line { color: #94a3b8; padding: 1px 0; }
        .tree-line span { color: #38bdf8; }
        .meta-row { margin-top: 6px; font-size: 11.5px; color: #94a3b8; }
        .meta-row strong { color: #cbd5e1; }
        .pill {
            display: inline-block; background: #1e293b; color: #38bdf8; padding: 1px 6px;
            border-radius: 4px; font-family: 'Consolas', monospace; font-size: 11px; margin: 2px 3px 0 0;
        }
        .pill-warn { color: #fb923c; }
        .pill-caller { color: #34d399; }
    </style>
</head>
<body>

<div id="graph-container">
    <div id="toolbar">
        <div class="badge"><span class="dot" style="background:#3b82f6;"></span>Class</div>
        <div class="badge"><span class="dot" style="background:#a855f7;"></span>Interface</div>
        <div class="badge"><span class="dot" style="background:#f59e0b;"></span>Abstract</div>
        <span style="color:#475569;">|</span>
        
        <label class="filter-label">
            <input type="checkbox" checked onchange="toggleEdgeType('EXTENDS', this.checked)">
            <span class="line-sample" style="background:#ef4444;"></span>Extends
        </label>
        <label class="filter-label">
            <input type="checkbox" checked onchange="toggleEdgeType('IMPLEMENTS', this.checked)">
            <span class="line-sample" style="border-top: 3px dashed #a855f7;"></span>Implements
        </label>
        <label class="filter-label">
            <input type="checkbox" checked onchange="toggleEdgeType('HAS_A', this.checked)">
            <span class="line-sample" style="background:#10b981;"></span>Has-A
        </label>
        <label class="filter-label">
            <input type="checkbox" checked onchange="toggleEdgeType('USES', this.checked)">
            <span class="line-sample" style="border-top: 2px dotted #94a3b8;"></span>Uses
        </label>

        <button onclick="resetFocus()">Tümünü Göster</button>

        <div class="search-wrapper">
            <input type="text" id="method-search" placeholder="🔍 Metot ara (örn: update, draw)..." oninput="searchMethod(this.value)">
            <div id="search-results"></div>
        </div>
    </div>
    <div id="network"></div>
</div>

<div id="sidebar">
    <div>
        <span id="class-type" class="type-tag">SINIF SEÇİLMEDİ</span>
        <h2 id="class-name" style="margin-top:8px;">Bir Sınıfa Tıklayın</h2>
    </div>

    <!-- Mekanik Kategori Filtresi -->
    <div id="mechanic-tabs" style="display:none;">
        <button class="mech-tab active" onclick="setMechanicFilter('ALL', this)">Tümü</button>
        <button class="mech-tab" onclick="setMechanicFilter('RENDER', this)">🎨 Animasyon</button>
        <button class="mech-tab" onclick="setMechanicFilter('GAMEPLAY', this)">⚙️ Oyun Mantığı</button>
        <button class="mech-tab" onclick="setMechanicFilter('INPUT', this)">🎮 Kontrol</button>
        <button class="mech-tab" onclick="setMechanicFilter('DATA', this)">💾 Veri/Ses</button>
    </div>

    <!-- Seçili Değişken Takip Bildirimi -->
    <div id="field-trace-banner">
        <span id="field-trace-text"></span>
        <button style="padding:2px 8px; font-size:11px; background:#475569;" onclick="clearFieldSelection()">Temizle</button>
    </div>

    <div>
        <div class="section-title">OOP İlişkileri</div>
        <ul id="relations-list"><li class="empty-msg">Detayları görmek için soldaki grafikten bir düğüm seçin veya yukarıdan metot arayın.</li></ul>
    </div>
    <div>
        <div class="section-title">
            <span>Değişkenler (Fields)</span>
            <span style="font-size:10px; color:#64748b; text-transform:none;">Kullanan metotları görmek için tıklayın</span>
        </div>
        <ul id="fields-list"><li class="empty-msg">-</li></ul>
    </div>
    <div>
        <div class="section-title">Kurucu Metotlar (Constructors)</div>
        <ul id="constructors-list"><li class="empty-msg">-</li></ul>
    </div>
    <div>
        <div class="section-title">Metotlar ve Mekanik Rolleri</div>
        <ul id="methods-list"><li class="empty-msg">-</li></ul>
    </div>
</div>

<script>
    const rawData = __GRAPH_DATA_PLACEHOLDER__;

    // Hızlı çağrı ağacı (Call Tree) oluşturmak için sınıf.metot haritası
    const methodIndex = {};
    rawData.nodes.forEach(n => {
        (n.methods || []).forEach(m => {
            methodIndex[`${n.id}.${m.name}()`] = m;
        });
    });

    const categoryLabels = {
        "RENDER":   "🎨 Animasyon",
        "GAMEPLAY": "⚙️ Mekanik",
        "INPUT":    "🎮 Kontrol",
        "DATA":     "💾 Veri/Ses",
        "GENERAL":  "Genel"
    };

    const nodeColors = {
        "CLASS":     { background: "#1d4ed8", border: "#60a5fa", highlight: { background: "#2563eb", border: "#ffffff" } },
        "INTERFACE": { background: "#7e22ce", border: "#c084fc", highlight: { background: "#9333ea", border: "#ffffff" } },
        "ABSTRACT":  { background: "#b45309", border: "#fbbf24", highlight: { background: "#d97706", border: "#ffffff" } }
    };

    const nodes = new vis.DataSet(rawData.nodes.map(n => ({
        id: n.id,
        label: n.label,
        type: n.type,
        fields: n.fields,
        constructors: n.constructors,
        methods: n.methods,
        shape: "box",
        margin: 12,
        font: { color: "#ffffff", size: 15, face: "Segoe UI", bold: true },
        color: nodeColors[n.type] || nodeColors["CLASS"],
        borderWidth: 2
    })));

    const allEdges = rawData.edges.map((e, idx) => {
        let color = "rgba(148, 163, 184, 0.45)";
        let dashes = false;
        let width = 1.5;
        let visibleLabel = "";

        if (e.relationType === "EXTENDS") {
            color = "#ef4444"; width = 3; visibleLabel = "EXTENDS";
        } else if (e.relationType === "IMPLEMENTS") {
            color = "#c084fc"; dashes = [6, 6]; width = 2.5; visibleLabel = "IMPLEMENTS";
        } else if (e.relationType === "HAS_A") {
            color = "#10b981"; width = 2.5; visibleLabel = "HAS_A";
        } else if (e.relationType === "USES") {
            color = "rgba(148, 163, 184, 0.45)"; dashes = [3, 5]; width = 1.3;
        }

        return {
            id: idx,
            from: e.from,
            to: e.to,
            relationType: e.relationType,
            label: visibleLabel,
            title: `${e.from} → ${e.to} [${e.relationType}] (${e.detail})`,
            detail: e.detail,
            arrows: { to: { enabled: true, scaleFactor: 0.85 } },
            color: { color: color, highlight: "#ffffff", hover: "#ffffff" },
            dashes: dashes,
            width: width,
            smooth: { type: "curvedCW", roundness: 0.12 },
            font: { color: "#cbd5e1", size: 10, strokeWidth: 3, strokeColor: "#0f172a" }
        };
    });

    const edges = new vis.DataSet(allEdges);

    const container = document.getElementById("network");
    const network = new vis.Network(container, { nodes, edges }, {
        physics: {
            enabled: true,
            barnesHut: {
                gravitationalConstant: -7500,
                centralGravity: 0.15,
                springLength: 230,
                damping: 0.15
            },
            stabilization: { iterations: 200 }
        },
        interaction: { hover: true, tooltipDelay: 100 }
    });

    let currentSelectedNodeId = null;
    let currentMechanicFilter = "ALL";
    let currentSelectedFieldName = null;
    let currentHighlightMethodSig = null;

    function toggleEdgeType(type, isChecked) {
        allEdges.forEach(edge => {
            if (edge.relationType === type) {
                edges.update({ id: edge.id, hidden: !isChecked });
            }
        });
    }

    network.on("click", function(params) {
        if (params.nodes.length === 0) {
            resetFocus();
            return;
        }
        focusNode(params.nodes[0], null);
    });

    function searchMethod(query) {
        const resultsDiv = document.getElementById("search-results");
        const q = query.trim().toLowerCase();
        if (!q) {
            resultsDiv.style.display = "none";
            return;
        }

        const matches = [];
        rawData.nodes.forEach(n => {
            (n.methods || []).forEach(m => {
                if (m.name.toLowerCase().includes(q) || m.signature.toLowerCase().includes(q)) {
                    matches.push({ className: n.id, method: m });
                }
            });
        });

        resultsDiv.innerHTML = "";
        if (matches.length === 0) {
            resultsDiv.innerHTML = '<div class="search-item"><span>Eşleşen metot bulunamadı.</span></div>';
        } else {
            matches.slice(0, 15).forEach(item => {
                const div = document.createElement("div");
                div.className = "search-item";
                const catText = categoryLabels[item.method.category] || "";
                div.innerHTML = `<strong>${item.method.name}() <small style="color:#94a3b8;">[${catText}]</small></strong><span>Sınıf: ${item.className}</span>`;
                div.onclick = () => {
                    resultsDiv.style.display = "none";
                    document.getElementById("method-search").value = "";
                    network.selectNodes([item.className]);
                    network.focus(item.className, { scale: 1.1, animation: true });
                    focusNode(item.className, item.method.signature);
                };
                resultsDiv.appendChild(div);
            });
        }
        resultsDiv.style.display = "block";
    }

    function setMechanicFilter(category, btnEl) {
        currentMechanicFilter = category;
        document.querySelectorAll(".mech-tab").forEach(b => b.classList.remove("active"));
        if (btnEl) btnEl.classList.add("active");
        if (currentSelectedNodeId) {
            renderSidebarContent(nodes.get(currentSelectedNodeId));
        }
    }

    function toggleFieldSelection(fieldName) {
        if (currentSelectedFieldName === fieldName) {
            clearFieldSelection();
        } else {
            currentSelectedFieldName = fieldName;
            if (currentSelectedNodeId) {
                renderSidebarContent(nodes.get(currentSelectedNodeId));
            }
        }
    }

    function clearFieldSelection() {
        currentSelectedFieldName = null;
        document.getElementById("field-trace-banner").style.display = "none";
        if (currentSelectedNodeId) {
            renderSidebarContent(nodes.get(currentSelectedNodeId));
        }
    }

    function buildCallTreeHtml(className, methodObj, depth = 0, visited = new Set()) {
        if (!methodObj || !methodObj.calls || methodObj.calls.length === 0 || depth >= 3) {
            return "";
        }
        let html = "";
        const indent = "&nbsp;&nbsp;".repeat(depth);
        methodObj.calls.forEach(callStr => {
            const fullKey = callStr.startsWith("this.")
                ? `${className}.${callStr.substring(5)}`
                : callStr;

            html += `<div class="tree-line">${indent}↳ <span>${escapeHtml(callStr)}</span></div>`;

            if (!visited.has(fullKey) && methodIndex[fullKey]) {
                const nextVisited = new Set(visited);
                nextVisited.add(fullKey);
                const targetClass = fullKey.split(".")[0];
                html += buildCallTreeHtml(targetClass, methodIndex[fullKey], depth + 1, nextVisited);
            }
        });
        return html;
    }

    function focusNode(nodeId, highlightMethodSig) {
        currentSelectedNodeId = nodeId;
        currentSelectedFieldName = null;
        currentHighlightMethodSig = highlightMethodSig;
        currentMechanicFilter = "ALL";

        document.getElementById("mechanic-tabs").style.display = "flex";
        document.querySelectorAll(".mech-tab").forEach((b, i) => b.classList.toggle("active", i === 0));
        document.getElementById("field-trace-banner").style.display = "none";

        const connectedNodes = new Set(network.getConnectedNodes(nodeId));
        connectedNodes.add(nodeId);

        nodes.forEach(node => {
            const isNeighbor = connectedNodes.has(node.id);
            const baseColor = nodeColors[node.type] || nodeColors["CLASS"];
            nodes.update({
                id: node.id,
                color: isNeighbor ? baseColor : { background: "#1e293b", border: "#334155" },
                font: { color: isNeighbor ? "#ffffff" : "#475569" }
            });
        });

        const selectedNode = nodes.get(nodeId);
        document.getElementById("class-type").innerText = selectedNode.type;
        document.getElementById("class-name").innerText = selectedNode.label;

        // OOP İlişkileri
        const relList = document.getElementById("relations-list");
        relList.innerHTML = "";
        const relatedEdges = rawData.edges.filter(e => e.from === nodeId || e.to === nodeId);

        if (relatedEdges.length === 0) {
            relList.innerHTML = '<li class="empty-msg">Bağlı sınıf yok.</li>';
        } else {
            relatedEdges.forEach(e => {
                const li = document.createElement("li");
                li.className = "simple-item rel-item";
                if (e.from === nodeId) {
                    li.innerText = `→ [${e.relationType}] ${e.to} (${e.detail})`;
                } else {
                    li.innerText = `← ${e.from} [${e.relationType}] (${e.detail})`;
                }
                relList.appendChild(li);
            });
        }

        // Kurucu Metotlar
        const ctorList = document.getElementById("constructors-list");
        ctorList.innerHTML = "";
        if (!selectedNode.constructors || selectedNode.constructors.length === 0) {
            ctorList.innerHTML = '<li class="empty-msg">Kurucu metot tanımlanmamış.</li>';
        } else {
            selectedNode.constructors.forEach(c => {
                const li = document.createElement("li");
                li.className = "simple-item ctor-item";
                li.innerText = c;
                ctorList.appendChild(li);
            });
        }

        renderSidebarContent(selectedNode);
    }

    function renderSidebarContent(selectedNode) {
        // 1. Değişkenleri (Fields) Mekanik Filtresine Göre Listele
        const fieldList = document.getElementById("fields-list");
        fieldList.innerHTML = "";
        const filteredFields = (selectedNode.fields || []).filter(f =>
            currentMechanicFilter === "ALL" || f.category === currentMechanicFilter
        );

        if (filteredFields.length === 0) {
            fieldList.innerHTML = '<li class="empty-msg">Bu kategoride değişken yok.</li>';
        } else {
            filteredFields.forEach(f => {
                const li = document.createElement("li");
                li.className = "field-card" + (currentSelectedFieldName === f.name ? " selected-field" : "");
                li.onclick = () => toggleFieldSelection(f.name);

                const badgeHtml = f.category !== "GENERAL"
                    ? `<span class="cat-badge cat-${f.category}">${categoryLabels[f.category]}</span>`
                    : "";

                li.innerHTML = `<span style="word-break:break-word;">${escapeHtml(f.signature)}</span>${badgeHtml}`;
                fieldList.appendChild(li);
            });
        }

        // Seçili değişken varsa bilgi bandını güncelle
        const banner = document.getElementById("field-trace-banner");
        if (currentSelectedFieldName) {
            banner.style.display = "flex";
            document.getElementById("field-trace-text").innerHTML =
                `🔎 <strong>${escapeHtml(currentSelectedFieldName)}</strong> değişkeni vurgulanıyor (<span style="color:#fb923c;">Turuncu: Değiştiren</span>, <span style="color:#38bdf8;">Mavi: Okuyan</span>)`;
        } else {
            banner.style.display = "none";
        }

        // 2. Metotları Mekanik Filtresine ve Değişken Seçimine Göre Listele
        const methList = document.getElementById("methods-list");
        methList.innerHTML = "";
        const filteredMethods = (selectedNode.methods || []).filter(m =>
            currentMechanicFilter === "ALL" || m.category === currentMechanicFilter
        );

        if (filteredMethods.length === 0) {
            methList.innerHTML = '<li class="empty-msg">Bu kategoride metot yok.</li>';
            return;
        }

        let targetCardToScroll = null;

        filteredMethods.forEach(m => {
            const card = document.createElement("li");
            card.className = "method-card";

            let fieldBadge = "";
            if (currentSelectedFieldName) {
                const isWriter = (m.mutatedFields || []).includes(currentSelectedFieldName);
                const isReader = (m.readFields || []).includes(currentSelectedFieldName);
                if (isWriter) {
                    card.classList.add("highlight-writer");
                    fieldBadge = `<span class="cat-badge" style="background:#7c2d12; color:#fdba74;">✏️ Değiştiriyor</span>`;
                } else if (isReader) {
                    card.classList.add("highlight-reader");
                    fieldBadge = `<span class="cat-badge" style="background:#0c4a6e; color:#7dd3fc;">👁️ Okuyor</span>`;
                } else {
                    card.classList.add("dimmed");
                }
            }

            if (currentHighlightMethodSig && m.signature === currentHighlightMethodSig) {
                card.classList.add("active");
                targetCardToScroll = card;
            }

            const catBadge = m.category !== "GENERAL"
                ? `<span class="cat-badge cat-${m.category}">${categoryLabels[m.category]}</span>`
                : "";

            const header = document.createElement("div");
            header.className = "method-header";
            header.innerHTML = `<span class="method-sig-text">${escapeHtml(m.signature)}</span>${fieldBadge}${catBadge}<span style="color:#64748b;">▼</span>`;
            header.onclick = () => card.classList.toggle("active");

            const body = document.createElement("div");
            body.className = "method-body";

            let html = "";
            if (m.javadoc) {
                html += `<div class="doc-box"><strong>📝 Geliştirici Notu:</strong> ${escapeHtml(m.javadoc)}</div>`;
            }
            html += `<div class="role-box"><strong>⚙️ Projedeki Rolü:</strong> ${escapeHtml(m.autoSummary)}</div>`;

            if (m.calledBy && m.calledBy.length > 0) {
                html += `<div class="meta-row"><strong>📥 Çağıranlar (Called By):</strong><br>` +
                        m.calledBy.map(c => `<span class="pill pill-caller">${escapeHtml(c)}</span>`).join("") + `</div>`;
            }

            const treeHtml = buildCallTreeHtml(selectedNode.id, m, 0, new Set([`${selectedNode.id}.${m.name}()`]));
            if (treeHtml) {
                html += `<div class="meta-row"><strong>🌳 Akış Zinciri (Call Tree):</strong><div class="call-tree-box">${treeHtml}</div></div>`;
            }

            if (m.mutatedFields && m.mutatedFields.length > 0) {
                html += `<div class="meta-row"><strong>✏️ Değiştirdiği Değişkenler:</strong><br>` +
                        m.mutatedFields.map(f => `<span class="pill pill-warn">${escapeHtml(f)}</span>`).join("") + `</div>`;
            }

            if (m.readFields && m.readFields.length > 0) {
                html += `<div class="meta-row"><strong>👁️ Okuduğu Değişkenler:</strong><br>` +
                        m.readFields.map(f => `<span class="pill">${escapeHtml(f)}</span>`).join("") + `</div>`;
            }

            body.innerHTML = html;
            card.appendChild(header);
            card.appendChild(body);
            methList.appendChild(card);
        });

        if (targetCardToScroll) {
            setTimeout(() => targetCardToScroll.scrollIntoView({ behavior: "smooth", block: "center" }), 100);
        }
    }

    function escapeHtml(str) {
        if (!str) return "";
        return str.replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;");
    }

    function resetFocus() {
        currentSelectedNodeId = null;
        currentSelectedFieldName = null;
        document.getElementById("mechanic-tabs").style.display = "none";
        document.getElementById("field-trace-banner").style.display = "none";
        nodes.forEach(node => {
            const baseColor = nodeColors[node.type] || nodeColors["CLASS"];
            nodes.update({
                id: node.id,
                color: baseColor,
                font: { color: "#ffffff" }
            });
        });
    }
</script>
</body>
</html>
""";
    }
}
