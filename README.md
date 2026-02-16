# CodeSandbox | Distributed RCE Engine

A highly scalable, asynchronous Remote Code Execution (RCE) engine built with Spring Boot, Docker, and RabbitMQ. This system acts as an automated judge (similar to LeetCode or Codeforces), capable of securely compiling, executing, and grading untrusted C++ and Java code against multiple hidden test cases.

## 🚀 System Architecture
* **API Gateway (Spring Boot):** Receives code submissions and instantly queues them to prevent server blocking.
* **Message Broker (RabbitMQ):** Acts as a shock absorber during high traffic, decoupling the API from the heavy execution workers.
* **Worker Nodes (Spring Boot + Docker):** Consumes queue messages, spins up ephemeral, heavily restricted Alpine Linux containers (`--memory=256m`, `--cpus=0.5`, `--network=none`), executes the code, and assesses the standard output against hidden database test cases.
* **Database (MySQL):** Persists submissions, test case inputs/outputs, and execution statistics.

## 🛡️ Security & Fault Tolerance
* **Containerization:** All user code is strictly sandboxed inside temporary Docker containers.
* **Resource Limits:** Docker `cgroups` enforce strict RAM and CPU limits to prevent system starvation.
* **Time Limit Exceeded (TLE) Defense:** Java `ProcessBuilder` enforces a strict 5-second timeout, instantly destroying any container caught in an infinite loop.
* **Network Isolation:** Internet access is completely disabled inside the container to prevent malicious network requests.

## 💻 Tech Stack
* **Backend:** Java 17, Spring Boot, Spring Data JPA
* **Infrastructure:** Docker, RabbitMQ
* **Database:** MySQL
* **Languages Supported:** Java, C++