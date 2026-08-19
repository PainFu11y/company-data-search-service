package com.example.companylens.controller;

import com.example.companylens.dto.SearchRequest;
import com.example.companylens.dto.SearchResponseDto;
import com.example.companylens.service.CompanySearchService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "Search")
@RestController
@RequestMapping("/api/search")
public class SearchController {

    private final CompanySearchService searchService;

    public SearchController(CompanySearchService searchService) {
        this.searchService = searchService;
    }

    @Operation(summary = "Search by one query")
    @GetMapping
    public SearchResponseDto search(@RequestParam("q") String q,
                                     @RequestParam(name = "forceRefresh", defaultValue = "false") boolean forceRefresh) {
        return searchService.search(new SearchRequest(List.of(q), forceRefresh));
    }

    @Operation(summary = "Search by one or more queries, merged into one result")
    @PostMapping
    public SearchResponseDto search(@RequestBody SearchRequest request) {
        return searchService.search(request);
    }
}
