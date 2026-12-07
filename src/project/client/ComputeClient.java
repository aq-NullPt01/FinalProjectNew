
package project.client;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Scanner;
import java.util.concurrent.TimeUnit;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.StatusRuntimeException;

import project.grpc.compute.ComputeJobRequest;
import project.grpc.compute.ComputeJobResponse;
import project.grpc.compute.ComputeServiceGrpc;
import project.grpc.compute.IntegerList;

/**
 * Frontend client for the gRPC compute engine.
 */
public class ComputeClient {

    private static final String HOST = "127.0.0.1";
    private static final int PORT = 50051;
    private static final int TIMEOUT = 60;
    private static final int SHUTDOWN_TIMEOUT = 5;

    /**
     * Starts the frontend application.
     *
     * @param args command-line arguments
     */
    public static void main(String[] args) {

        ManagedChannel channel = ManagedChannelBuilder
                .forAddress(HOST, PORT)
                .usePlaintext()
                .build();

        ComputeServiceGrpc.ComputeServiceBlockingStub stub =
                ComputeServiceGrpc.newBlockingStub(channel);

        try (Scanner scanner = new Scanner(System.in)) {

            boolean running = true;

            while (running) {

                printMenu();

                if (!scanner.hasNextLine()) {
                    break;
                }

                String choice = scanner.nextLine().trim();
                
                switch (choice) {

                    case "1":
                        submitJob(scanner, stub, false);
                        break;

                    case "2":
                        submitJob(scanner, stub, true);
                        break;

                    case "3":
                        running = false;
                        break;

                    default:
                        System.out.println(
                                "Invalid option. Try again.");
                        break;
                }
            }

        } finally {

            channel.shutdownNow();

            try {
                channel.awaitTermination(
                        SHUTDOWN_TIMEOUT,
                        TimeUnit.SECONDS);

            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
            }
        }

        System.out.println("Compute client closed.");
    }

    /**
     * Displays the frontend menu.
     */
    private static void printMenu() {

        System.out.println();
        System.out.println("==============================");
        System.out.println(" PYTHAGOREAN TRIPLES ENGINE");
        System.out.println("==============================");
        System.out.println("1. Enter integers manually");
        System.out.println("2. Upload an input file");
        System.out.println("3. Exit");
        System.out.print("Select an option: ");
        System.out.flush();
    }
    /**
     * Builds and submits a computation request.
     *
     * @param scanner user input scanner
     * @param stub gRPC client stub
     * @param fileInput whether file input is selected
     */
    private static void submitJob(
            Scanner scanner,
            ComputeServiceGrpc.ComputeServiceBlockingStub stub,
            boolean fileInput) {

        try {

            ComputeJobRequest.Builder request =
                    ComputeJobRequest.newBuilder();

            if (fileInput) {

                System.out.print("Enter input file path: ");

                String inputPath =
                        scanner.nextLine().trim();

                String contents = Files.readString(
                        Path.of(inputPath),
                        StandardCharsets.UTF_8);

                request.setFileContents(contents);

            } else {

                System.out.print(
                        "Enter comma-separated integers: ");

                String input =
                        scanner.nextLine().trim();

                request.setNumbers(parseIntegers(input));
            }

            System.out.print("Enter output file path: ");

            String outputPath =
                    scanner.nextLine().trim();

            if (outputPath.isEmpty()) {

                throw new IllegalArgumentException(
                        "Output path cannot be empty.");
            }

            request.setOutputPath(outputPath);

            System.out.print(
                    "Input/result delimiter "
                    + "(Enter for default ':'): ");

            String inputDelimiter = scanner.nextLine();

            if (!inputDelimiter.isEmpty()) {

                request.setInputResultDelimiter(
                        inputDelimiter);
            }

            System.out.print(
                    "Result delimiter "
                    + "(Enter for default ';'): ");

            String resultDelimiter = scanner.nextLine();

            if (!resultDelimiter.isEmpty()) {

                request.setResultDelimiter(
                        resultDelimiter);
            }

            System.out.println();
            System.out.println("Submitting computation...");

            ComputeJobResponse response = stub
                    .withDeadlineAfter(
                            TIMEOUT, TimeUnit.SECONDS)
                    .submitJob(request.build());

            printResponse(response, outputPath);

        } catch (IOException exception) {

            System.out.println(
                    "Unable to read input file: "
                    + exception.getMessage());

        } catch (IllegalArgumentException exception) {

            System.out.println(
                    "Invalid input: "
                    + exception.getMessage());

        } catch (StatusRuntimeException exception) {

            System.out.println(
                    "Network request failed: "
                    + exception.getStatus());
        }
    }

    /**
     * Converts typed input into a Protocol Buffers list.
     *
     * @param input user-entered integers
     * @return Protocol Buffers integer list
     */
    private static IntegerList parseIntegers(String input) {

        if (input.trim().isEmpty()) {

            throw new IllegalArgumentException(
                    "At least one integer is required.");
        }

        IntegerList.Builder numbers =
                IntegerList.newBuilder();

        String[] values = input.trim().split("[,\\s]+");

        for (String value : values) {

            try {

                numbers.addValues(
                        Integer.parseInt(value));

            } catch (NumberFormatException exception) {

                throw new IllegalArgumentException(
                        "Invalid integer: " + value,
                        exception);
            }
        }

        return numbers.build();
    }

    /**
     * Displays the server response.
     *
     * @param response response from the compute server
     * @param outputPath requested output destination
     */
    private static void printResponse(
            ComputeJobResponse response,
            String outputPath) {

        System.out.println();
        System.out.println("==============================");

        if (response.getAccepted()) {

            System.out.println("JOB SUCCESSFUL");

            System.out.println(
                    "Output file: " + outputPath);

        } else {

            System.out.println("JOB FAILED");
        }

        System.out.println(
                "Job ID: " + response.getJobId());

        System.out.println(
                "Message: " + response.getMessage());

        System.out.println("==============================");
    }
}
