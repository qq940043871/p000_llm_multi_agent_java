package com.multiagent.v2.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SkillInfoDTO {
    private String id;
    private String name;
    private String description;
    private String category;
    private String author;
    private String version;
    private Long downloads;
    private Long stars;
    private Boolean installed;
    private String url;
}
