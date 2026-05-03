package com.multiagent.v2.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FileTreeNode {

    private String name;
    private String path;
    private String relativePath;
    private NodeType type;
    private Long size;
    private String extension;
    private Long lastModified;
    private List<FileTreeNode> children;

    public enum NodeType {
        FILE, DIRECTORY
    }
}
