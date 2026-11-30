# Pythagorean Theorem Triple Finder

This system will use The Pythagorean Theorem to find all sets of the positive integers a, b, and c up to a user-provided integer where:

a^2 + b^2 = c^2

For instance, if the input is 10, the system will search values from 1 through 10 and find the Pythagorean triples that satisfy the theorem.


Example input:  10


Example output:   (3,4,5),(6,8,10)


![System Design Diagram](images/PythSystemDia.png)



## Checkpoint 6: Multi-threaded Compute Engine

### Overview
The compute engine supports both single-threaded and
multi-threaded execution of Pythagorean triple computations.

### Thread Limit
The multi-threaded implementation uses
Executors.newFixedThreadPool(4), allowing a maximum of
four worker threads per submitted job.

Four threads were selected to improve computation performance
while limiting resource consumption within each job.
Simultaneous user jobs may each have their own thread pool.

### Implementation
- ComputeEngineAPIImpl: Single-threaded implementation.
- MultiThreadedComputeEngineAPIImpl: Multi-threaded implementation.
- AbstractComputeEngine: Shares constructor initialization
  and job response generation.
- JobHandler: Shares input validation, computation,
  output formatting, and data storage operations.

### Result Ordering
Each computation is submitted independently to the thread pool.
A List of Future objects stores the tasks in the original
input order. Future.get() retrieves the results in that same
order, ensuring consistent output between both implementations.

### Resource Management
The executor is shut down after each job completes or fails.
Existing input validation and exception handling are preserved.

