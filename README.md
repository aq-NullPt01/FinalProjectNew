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
