package com.example.credit.interfaces.web;

import com.example.credit.application.collection.CollectionApplicationService;
import com.example.credit.application.collection.dto.CollectionTaskDTO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** 贷后接口：逾期扫描 / 催收任务。 */
@RestController
@RequestMapping("/api/collection")
@RequiredArgsConstructor
public class CollectionController {

    private final CollectionApplicationService collectionApplicationService;

    /** 逾期扫描（生产由日切调度触发）。 */
    @PostMapping("/scan")
    public ApiResponse<Integer> scan(@RequestParam String asOfDate) {
        return ApiResponse.ok(collectionApplicationService.scan(asOfDate));
    }

    @GetMapping("/tasks")
    public ApiResponse<List<CollectionTaskDTO>> tasks() {
        return ApiResponse.ok(collectionApplicationService.listTasks());
    }
}
