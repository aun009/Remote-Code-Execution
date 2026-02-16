package com.arun.rce.controller;

import com.arun.rce.dto.SubmissionRequest;
import com.arun.rce.entity.Submission;
import com.arun.rce.service.CodeExecutionService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/execute")
public class CodeExecutionController {

    private final CodeExecutionService codeExecutionService;

    public CodeExecutionController(CodeExecutionService codeExecutionService) {
        this.codeExecutionService = codeExecutionService;
    }

    @PostMapping("/run")
    public Submission executeCode(@RequestBody SubmissionRequest request) {
        return codeExecutionService.submitCodeToQueue(request);
    }

    @GetMapping("/{id}")
    public Submission getSubmission(@PathVariable Long id) {
        return codeExecutionService.getSubmission(id);
    }
}