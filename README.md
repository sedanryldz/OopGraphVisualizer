# OOP Graph Visualizer

A desktop static code analysis tool built with Java (`JavaParser`) that scans Java projects and visualizes inter-class OOP relationships (`extends`, `implements`, `has-a`, `uses`), method roles, field read/write dependencies, and execution call trees as an interactive, offline-ready HTML graph.

## Features
- **OOP Relationship Graph:** Visualizes inheritance, interface realization, composition (`has-a`), and dependency (`uses`) relationships with color-coded directed edges.
- **Mechanics & Responsibility Clustering:** Automatically categorizes methods and fields into *Animation/Rendering (Render)*, *Game Logic (Gameplay)*, *User Control (Input)*, and *Data/Audio (Data)* modules.
- **Field Impact Analysis:** Highlights methods that mutate (`Writer`) or read (`Reader`) a selected class field.
- **Execution Call Tree & Role Summary:** Generates automatic role summaries for each method and displays downstream method invocations in a hierarchical tree structure.
- **Offline Export:** Generates a standalone `<ProjectName>-map.html` file that runs in any browser without requiring an internet connection.

## How to Run
Open the project in NetBeans or any Maven-supported IDE, run `OopGraphVisualizer.java`, and select the root folder (or `src` directory) of the Java project you want to analyze.
