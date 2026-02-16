package com.arun.rce.dto;

import java.util.List;

public class SubmissionRequest {
    private String code;
    private String language;
    private List<TestCaseDto> testCases;

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getLanguage() { return language; }
    public void setLanguage(String language) { this.language = language; }
    public List<TestCaseDto> getTestCases() { return testCases; }
    public void setTestCases(List<TestCaseDto> testCases) { this.testCases = testCases; }
}