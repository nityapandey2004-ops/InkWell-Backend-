package com.inkwell.post.dto;

public class CategorySummaryDTO {
    private Long categoryId;
    private String name;

    public CategorySummaryDTO() {
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public void setCategoryId(Long categoryId) {
        this.categoryId = categoryId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }
}
