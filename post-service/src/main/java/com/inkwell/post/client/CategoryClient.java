package com.inkwell.post.client;

import com.inkwell.post.dto.CategorySummaryDTO;
import com.inkwell.post.dto.TagSummaryDTO;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

@FeignClient(name = "CATEGORY-SERVICE")
public interface CategoryClient {

    @GetMapping("/api/categories/post/{postId}")
    List<CategorySummaryDTO> getCategoriesByPost(@PathVariable("postId") Long postId);

    @GetMapping("/api/tags/post/{postId}")
    List<TagSummaryDTO> getTagsByPost(@PathVariable("postId") Long postId);
}
