package com.branch.integration.github.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonPropertyOrder;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonPropertyOrder({"user_name", "display_name", "avatar", "geo_location", "email", "url", "created_at", "repos"})
public class UserDataResponse {
    @JsonProperty("user_name")
    private String userName;
    
    @JsonProperty("display_name")
    private String displayName;
    
    private String avatar;
    
    @JsonProperty("geo_location")
    private String geoLocation;
    
    private String email;
    private String url;
    
    @JsonProperty("created_at")
    private String createdAt;
    
    private List<RepoInfo> repos;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    @JsonPropertyOrder({"name", "url"})
    public static class RepoInfo {
        private String name;
        private String url;
    }
}
