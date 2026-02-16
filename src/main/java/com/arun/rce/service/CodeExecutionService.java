package com.arun.rce.service;

import com.arun.rce.config.RabbitMQConfig;
import com.arun.rce.dto.SubmissionRequest;
import com.arun.rce.dto.TestCaseDto;
import com.arun.rce.entity.Submission;
import com.arun.rce.repository.SubmissionRepository;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Service
public class CodeExecutionService {

    private final SubmissionRepository repository;
    private final RabbitTemplate rabbitTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper(); // Parses JSON

    public CodeExecutionService(SubmissionRepository repository, RabbitTemplate rabbitTemplate) {
        this.repository = repository;
        this.rabbitTemplate = rabbitTemplate;
    }

    // 1. THE PRODUCER
    public Submission submitCodeToQueue(SubmissionRequest request) {
        Submission submission = new Submission();
        submission.setLanguage(request.getLanguage());
        submission.setCode(request.getCode());
        submission.setStatus("PENDING");
        submission.setTotalTestCases(request.getTestCases() != null ? request.getTestCases().size() : 0);

        try {
            // Save the array of test cases into the database as a JSON string
            submission.setTestCasesJson(objectMapper.writeValueAsString(request.getTestCases()));
        } catch (Exception e) {
            submission.setTestCasesJson("[]");
        }

        submission = repository.save(submission);
        rabbitTemplate.convertAndSend(RabbitMQConfig.EXCHANGE_NAME, RabbitMQConfig.ROUTING_KEY, submission.getId());
        return submission;
    }

    // 2. THE CONSUMER (THE JUDGE)
    @RabbitListener(queues = RabbitMQConfig.QUEUE_NAME)
    public void processCodeFromQueue(Long submissionId) {
        Submission submission = repository.findById(submissionId).orElseThrow();
        submission.setStatus("PROCESSING");
        repository.save(submission);

        String folderId = UUID.randomUUID().toString();
        Path tempDir = Paths.get("/tmp/codesandbox/" + folderId);

        try {
            Files.createDirectories(tempDir);
            String fileName = submission.getLanguage().equalsIgnoreCase("Java") ? "Solution.java" : "Solution.cpp";
            Path sourceFile = tempDir.resolve(fileName);
            Files.writeString(sourceFile, submission.getCode());

            // Retrieve test cases from the database
            List<TestCaseDto> testCases = objectMapper.readValue(submission.getTestCasesJson(), new TypeReference<>() {});

            int passedCount = 0;

            // ==========================================
            // THE MULTI-TEST CASE LOOP
            // ==========================================
            for (int i = 0; i < testCases.size(); i++) {
                TestCaseDto testCase = testCases.get(i);

                String[] command;
                if (submission.getLanguage().equalsIgnoreCase("Java")) {
                    command = new String[]{"docker", "run", "-i", "--rm", "--memory=256m", "--cpus=0.5", "--network=none", "-v", tempDir.toAbsolutePath() + ":/app", "-w", "/app", "eclipse-temurin:17-jdk-alpine", "java", "Solution.java"};
                } else {
                    command = new String[]{"docker", "run", "-i", "--rm", "--memory=256m", "--cpus=0.5", "--network=none", "-v", tempDir.toAbsolutePath() + ":/app", "-w", "/app", "gcc", "sh", "-c", "g++ Solution.cpp -o main && ./main"};
                }

                ProcessBuilder processBuilder = new ProcessBuilder(command);
                processBuilder.redirectErrorStream(true);
                Process process = processBuilder.start();

                // Inject STDIN
                if (testCase.getInput() != null && !testCase.getInput().isEmpty()) {
                    java.io.BufferedWriter writer = new java.io.BufferedWriter(new java.io.OutputStreamWriter(process.getOutputStream()));
                    writer.write(testCase.getInput());
                    writer.flush();
                    writer.close();
                }

                boolean finished = process.waitFor(5, TimeUnit.SECONDS);

                if (!finished) {
                    process.destroyForcibly();
                    submission.setStatus("TIME_LIMIT_EXCEEDED on Test Case " + (i + 1));
                    repository.save(submission);
                    return; // Break out completely
                }

                // Read STDOUT
                BufferedReader reader = new BufferedReader(new InputStreamReader(process.getInputStream()));
                StringBuilder output = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    output.append(line).append("\n");
                }
                String finalOutput = output.toString().trim();

                // Compare Results
                if (testCase.getExpectedOutput() != null && finalOutput.equals(testCase.getExpectedOutput().trim())) {
                    passedCount++; // It passed this specific case!
                } else {
                    // IT FAILED! Record exactly which test case killed it.
                    submission.setStatus("WRONG_ANSWER on Test Case " + (i + 1));
                    submission.setOutput("Expected: " + testCase.getExpectedOutput() + " | But got: " + finalOutput);
                    submission.setPassedTestCases(passedCount);
                    repository.save(submission);
                    return; // Stop running further test cases
                }
            }

            // If the loop finishes naturally, the code survived ALL test cases!
            submission.setStatus("ACCEPTED");
            submission.setPassedTestCases(passedCount);
            submission.setOutput("All test cases passed successfully!");
            repository.save(submission);

        } catch (Exception e) {
            submission.setStatus("SYSTEM_ERROR");
            submission.setOutput(e.getMessage());
            repository.save(submission);
        }
    }

    public Submission getSubmission(Long id) {
        return repository.findById(id).orElseThrow();
    }
}