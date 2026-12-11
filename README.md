# Pythagorean Theorem Triple Finder

This system will use The Pythagorean Theorem to find all sets of the positive integers a, b, and c up to a user-provided integer where:

a^2 + b^2 = c^2

For instance, if the input is 10, the system will search values from 1 through 10 and find the Pythagorean triples that satisfy the theorem.


Example input:  10


Example output:   (3,4,5),(6,8,10)


![System Design Diagram](images/PythSystemDia.png)




## Checkpoint 6: Multi-threaded Compute Engine

### Overview

The compute engine supports single-threaded and multi-threaded
execution of Pythagorean triple computations.

### Shared Thread Pool

Following Checkpoint 6 feedback, the JobHandler uses one shared
ExecutorService with a fixed pool of four worker threads.

The executor is declared as a static final field so that
concurrent parallel jobs share the same thread pool.

This limits parallel computation to four worker threads
within the application process, regardless of the number
of concurrent users.

Additional computation tasks wait in the shared task queue.

### Shared Implementation

Both compute engine implementations share input validation,
computation logic, output formatting, data storage operations,
and response generation.

### Result Ordering

Future objects are stored and retrieved in the original
input order, ensuring that parallel execution produces
the same ordered output as sequential execution.

### Resource Management

The shared executor remains available throughout the
application lifetime. Individual jobs do not shut it down.

Unfinished tasks belonging to failed or interrupted jobs
are cancelled when possible.

### Checkpoint 6 Feedback Corrections

- Replaced per-job executors with one shared executor.
- Limited parallel computation to four worker threads.
- Removed generated bin files from Git tracking.
- Removed temporary manual testing files from Git tracking.
- Removed the duplicate Gson dependency.
- Updated .gitignore to prevent generated files from
  being committed again.

## Checkpoint 7 – Part 1: gRPC Compute Server

### Network Communication

The compute engine was extended to support network communication using gRPC and Protocol Buffers. The `compute_engine.proto` file defines the network service, computation requests, and computation responses.

The compute server listens on localhost using port 50051. The `ComputeGrpcService` class converts incoming Protocol Buffers requests into the existing Network API job requests, allowing the existing computation engine to be reused.

### Supported Features

- Integer list input
- Uploaded file contents
- Output file destinations
- Default and custom result delimiters
- Successful and unsuccessful job responses
- Multithreaded computation
- Input validation and exception handling

### Running the Compute Server

```bash
./gradlew --console=plain runComputeServer
```

The server remains active while waiting for incoming computation requests. Press Control+C to stop the server.

### Integration Testing

The `TestComputeGrpcService` class verifies network communication using real gRPC client and server implementations.

The integration tests cover integer list input, uploaded file contents, missing input, invalid input, and custom delimiters.

Temporary output directories are used to prevent unnecessary generated files from being committed to the repository.

Run the networking integration tests using:

```bash
./gradlew test --tests "*TestComputeGrpcService"
```

Run the complete test suite using:

```bash
./gradlew clean test
```
## Checkpoint 7 – Part 2: Java Frontend Client

A Java frontend application was implemented to communicate with the compute server using gRPC and Protocol Buffers.

### Features

- Manual integer input.
- Input file uploads.
- Configurable output file destinations.
- Default and custom delimiters.
- Job completion notifications.
- Input validation and exception handling.
- Network failure handling.

### Running the Application

Start the compute server:

```bash
./gradlew --console=plain runComputeServer
```

Start the frontend in a separate Terminal window:

```bash
./gradlew --no-daemon --console=plain runComputeClient
```

### Testing Results

The frontend was tested using manual integer input, file uploads, custom delimiters, invalid integers, missing files, server-side failures, and unavailable network connections.

The complete automated test suite and Gradle check task both completed successfully.

```bash
./gradlew clean test
./gradlew check
```
## Checkpoint 7 – Part 3: Remote Data Storage API

### Overview

The Data Storage API was moved into an independent Java process. Communication between the compute server and the storage server is implemented using gRPC and Protocol Buffers.

The GrpcDataStorageClient implements the existing DataStorageAPI interface, allowing the compute engine to access remote storage without modifying the computation logic or the JobHandler.

### System Architecture

The application consists of three independent processes:

1. Frontend Client – collects user input, uploads files, submits computation requests, and displays job completion notifications.
2. Compute Server – receives computation requests on port 50051, coordinates multithreaded computation, and communicates with the remote storage server.
3. Data Storage Server – receives storage requests on port 50052 and performs input and output operations.

### New Components

- data_storage.proto: Defines the remote storage communication protocol.
- DataStorageGrpcService.java: Implements the remote storage service.
- DataStorageServer.java: Starts the independent storage server.
- GrpcDataStorageClient.java: Implements the existing DataStorageAPI using gRPC.
- TestRemoteDataStorage.java: Verifies remote storage and end-to-end computation.

### Running the Application

Start the storage server in the first Terminal window:

```bash
./gradlew --console=plain runDataStorageServer
```

Start the compute server in the second Terminal window:

```bash
./gradlew --console=plain runComputeServer
```

Start the frontend in the third Terminal window:

```bash
./gradlew --no-daemon --console=plain runComputeClient
```

The frontend supports manually entered integers, uploaded input files, configurable output destinations, and custom delimiters.

Output files are written to the storage server's filesystem.

### Exception Handling

Storage exceptions are propagated through gRPC to the compute server. The compute server converts these exceptions into unsuccessful job responses, which are displayed by the frontend.

### Testing

The remote storage implementation was tested using in-memory input, file-based input, remote file output, uploaded file contents, custom delimiters, missing input files, and unavailable storage connections.

Manual testing was also performed using three independent Java processes.

Run the remote storage integration tests:

```bash
./gradlew test --tests "*TestRemoteDataStorage"
```

Run the complete automated test suite:

```bash
./gradlew clean test
./gradlew check
```

### Checkpoint 6 Feedback

The parallel computation engine uses a shared executor with a maximum of four computation workers across concurrent jobs. Unnecessary generated files were removed from Git tracking, and the duplicate Gson dependency was removed.