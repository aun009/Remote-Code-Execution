package com.arun.rce.entity;


import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Entity
@Data
@Table(name = "submissions")
public class Submission {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String language;

    @Column(columnDefinition = "TEXT")
    private String code;

    private String status;

    @Column(columnDefinition = "TEXT")
    private String output;

    @Column(columnDefinition = "TEXT")
    private String testCasesJson;

    private Integer passedTestCases = 0;
    private Integer totalTestCases = 0;

    private LocalDateTime submittedAt;

    @Column(columnDefinition = "TEXT")
    private String hiddenInput; // The STDIN we will feed to the program

    @Column(columnDefinition = "TEXT")
    private String expectedOutput; // What the program SHOULD print

    private boolean passed; // True if output matches expectedOutput

    @PrePersist
    protected void onCreate() {
        this.submittedAt = LocalDateTime.now();
    }

}
