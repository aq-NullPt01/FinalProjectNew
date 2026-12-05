package project.handler;

import java.util.ArrayList;

import java.util.List;
import java.util.Objects;

import project.conceptual.ComputationAPI;
import project.conceptual.ComputationRequest;
import project.conceptual.ComputationResult;
import project.network.JobRequest;
import project.network.ResultDelimiters;
import project.process.DataStorageAPI;
import project.process.IntegerData;
import project.process.OutputData;

import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

public class JobHandler {

	
	 private static final int MAX_THREADS = 4;

	// Shared computation pool for all jobs.
	    private static final ExecutorService EXECUTOR =
	            Executors.newFixedThreadPool(
	                    MAX_THREADS, task -> {
	                        Thread worker = new Thread(task);
	                        worker.setDaemon(true);
	                        return worker;
	                    });

	    private final DataStorageAPI storage;
	    private final ComputationAPI computation;

	    public JobHandler(DataStorageAPI storage, ComputationAPI computation) {

	        this.storage = Objects.requireNonNull(storage, "DataStorageAPI cannot be null");

	        this.computation = Objects.requireNonNull(computation, "ComputationAPI cannot be null");
	    }

	    // Execute a single-threaded job.
	    public void execute(JobRequest job) {

	        List<Integer> limits = readInput(job);

	        List<ComputationResult> results =new ArrayList<>();

	        for (int limit : limits) {
	            results.add(computeResult(limit));
	        }

	        writeResults(job, limits, results);
	    }

	    // Execute a multi-threaded job.
	    public void executeParallel(JobRequest job) {

	        List<Integer> limits = readInput(job);

	        List<Future<ComputationResult>> futures =new ArrayList<>();

	        List<ComputationResult> results =new ArrayList<>();

	        try {

	            // Submit tasks to the shared thread pool.
	            for (int limit : limits) {

	                futures.add(EXECUTOR.submit( () -> computeResult(limit)));
	            }

	            // Preserve the original input ordering.
	            for (Future<ComputationResult> future : futures) {
	                results.add(future.get());
	            }

	            writeResults(job, limits, results);

	        } catch (InterruptedException exception) {

	            Thread.currentThread().interrupt();

	            throw new IllegalStateException("Computation interrupted", exception);

	        } catch (ExecutionException exception) {

	            throw new IllegalStateException("Parallel computation failed: " + exception.getCause(),exception.getCause());

	        } finally {

	            // Cancel unfinished tasks belonging to this job.
	            // Do not shut down the shared executor.
	            for (Future<ComputationResult> future : futures) {

	                if (!future.isDone()) {
	                    future.cancel(true);
	                }
	            }
	        }
	    }

	    // Shared input validation and reading.
	    private List<Integer> readInput(JobRequest job) {

	        Objects.requireNonNull(job, "JobRequest cannot be null");

	        Objects.requireNonNull(job.getInputSource(),"Input source cannot be null");

	        Objects.requireNonNull( job.getOutputDestination(),"Output destination cannot be null");

	        IntegerData input =storage.readInputData(job.getInputSource());

	        if (input == null) {
	            throw new IllegalStateException("Data storage returned null input");
	        }

	        List<Integer> limits = input.getValues();

	        if (limits == null) {
	            throw new IllegalStateException( "Input values cannot be null");
	        }

	        List<Integer> validatedLimits =
	                new ArrayList<>(limits);

	        for (int i = 0; i < validatedLimits.size(); i++) {

	            if (validatedLimits.get(i) == null) {

	                throw new IllegalArgumentException( "Input value at index " + i + " cannot be null");
	            }
	        }

	        return validatedLimits;
	    }

	    // Shared computation logic.
	    private ComputationResult computeResult(int limit) {

	        ComputationRequest request = () -> limit;

	        ComputationResult result =computation.compute(request);

	        if (result == null) {

	            throw new IllegalStateException( "Computation returned null result");
	        }

	        if (result.getPythagoreanTriples() == null) {

	            throw new IllegalStateException("Computation returned null triples");
	        }

	        return result;
	    }

	    // Shared output formatting and writing.
	    private void writeResults(JobRequest job,List<Integer> limits,List<ComputationResult> results) {

	        StringBuilder text = new StringBuilder();

	        ResultDelimiters delimiters = job.getDelimiters();

	        if (delimiters == null) {
	            delimiters = ResultDelimiters.defaults();
	        }

	        for (int i = 0; i < limits.size(); i++) {

	            if (i > 0) {

	                text.append(delimiters.getResultDelimiter());
	            }

	            text.append(limits.get(i));

	            String inputResultDelimiter =delimiters.getInputResultDelimiter();

	            if (!inputResultDelimiter.equals(delimiters.getResultDelimiter())) {

	                text.append(inputResultDelimiter);
	            }

	            text.append(String.join(",",results.get(i).getPythagoreanTriples()));
	        }

	        final String formatted = text.toString();

	        OutputData output = () -> formatted;

	        storage.writeOutputData(job.getOutputDestination(),output);
	    }
}