
package project.server;

import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;

import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import io.grpc.Server;
import io.grpc.netty.shaded.io.grpc.netty.NettyServerBuilder;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import project.conceptual.ComputationAPIImpl;
import project.grpc.compute.ComputeJobRequest;
import project.grpc.compute.ComputeJobResponse;
import project.grpc.compute.ComputeServiceGrpc;
import project.grpc.compute.IntegerList;
import project.network.ComputeEngineAPI;
import project.network.MultiThreadedComputeEngineAPIImpl;
import project.process.DataStorageAPIImpl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Integration tests for the gRPC compute service.
 */
public class TestComputeGrpcService {

    private static final int TIMEOUT = 10;

    private Server server;
    private ManagedChannel channel;

    private ComputeServiceGrpc.ComputeServiceBlockingStub stub;

    @TempDir
    Path tempDirectory;

    /**
     * Starts a real gRPC server before each test.
     *
     * @throws Exception if the server cannot start
     */
    @BeforeEach
    public void setUp() throws Exception {

        ComputeEngineAPI engine =
                new MultiThreadedComputeEngineAPIImpl(
                        new DataStorageAPIImpl(),
                        new ComputationAPIImpl());

        server = NettyServerBuilder
                .forAddress(new InetSocketAddress(
                        "127.0.0.1", 0))
                .addService(new ComputeGrpcService(engine))
                .build()
                .start();

        channel = ManagedChannelBuilder
                .forAddress("127.0.0.1", server.getPort())
                .usePlaintext()
                .build();

        stub = ComputeServiceGrpc
                .newBlockingStub(channel);
    }

    /**
     * Stops the client and server after each test.
     *
     * @throws Exception if shutdown is interrupted
     */
    @AfterEach
    public void tearDown() throws Exception {

        if (channel != null) {
            channel.shutdownNow();
        }

        if (server != null) {
            server.shutdownNow();
        }

        if (channel != null) {
            channel.awaitTermination(
                    TIMEOUT, TimeUnit.SECONDS);
        }

        if (server != null) {
            server.awaitTermination(
                    TIMEOUT, TimeUnit.SECONDS);
        }
    }

    /**
     * Verifies computation using a list of integers.
     *
     * @throws Exception if output cannot be read
     */
    @Test
    public void testIntegerListInput() throws Exception {

        Path output =
                tempDirectory.resolve("results.txt");

        IntegerList numbers = IntegerList.newBuilder()
                .addAllValues(List.of(1, 5, 10))
                .build();

        ComputeJobRequest request =
                ComputeJobRequest.newBuilder()
                        .setNumbers(numbers)
                        .setOutputPath(output.toString())
                        .build();

        ComputeJobResponse response = stub
                .withDeadlineAfter(
                        TIMEOUT, TimeUnit.SECONDS)
                .submitJob(request);

        assertTrue(response.getAccepted());
        assertFalse(response.getJobId().isEmpty());
        assertTrue(Files.exists(output));

        assertEquals(
                "1:;5:3,4,5;10:3,4,5,6,8,10",
                Files.readString(output));
    }

    /**
     * Verifies computation using uploaded file contents.
     *
     * @throws Exception if output cannot be read
     */
    @Test
    public void testFileContentsInput() throws Exception {

        Path output =
                tempDirectory.resolve("fileResults.txt");

        ComputeJobRequest request =
                ComputeJobRequest.newBuilder()
                        .setFileContents("1,5,10")
                        .setOutputPath(output.toString())
                        .build();

        ComputeJobResponse response = stub
                .withDeadlineAfter(
                        TIMEOUT, TimeUnit.SECONDS)
                .submitJob(request);

        assertTrue(response.getAccepted());
        assertTrue(Files.exists(output));

        assertEquals(
                "1:;5:3,4,5;10:3,4,5,6,8,10",
                Files.readString(output));
    }

    /**
     * Verifies that missing input is rejected.
     */
    @Test
    public void testMissingInput() {

        Path output =
                tempDirectory.resolve("invalid.txt");

        ComputeJobRequest request =
                ComputeJobRequest.newBuilder()
                        .setOutputPath(output.toString())
                        .build();

        ComputeJobResponse response = stub
                .withDeadlineAfter(
                        TIMEOUT, TimeUnit.SECONDS)
                .submitJob(request);

        assertFalse(response.getAccepted());
        assertFalse(Files.exists(output));
    }

    /**
     * Verifies that invalid integers are rejected.
     */
    @Test
    public void testInvalidFileContents() {

        Path output =
                tempDirectory.resolve("invalidFile.txt");

        ComputeJobRequest request =
                ComputeJobRequest.newBuilder()
                        .setFileContents("1,abc,10")
                        .setOutputPath(output.toString())
                        .build();

        ComputeJobResponse response = stub
                .withDeadlineAfter(
                        TIMEOUT, TimeUnit.SECONDS)
                .submitJob(request);

        assertFalse(response.getAccepted());
        assertFalse(Files.exists(output));
    }

    /**
     * Verifies that custom delimiters are supported.
     *
     * @throws Exception if output cannot be read
     */
    @Test
    public void testCustomDelimiters() throws Exception {

        Path output =
                tempDirectory.resolve("custom.txt");

        ComputeJobRequest request =
                ComputeJobRequest.newBuilder()
                        .setNumbers(IntegerList.newBuilder()
                                .addAllValues(List.of(5, 10))
                                .build())
                        .setOutputPath(output.toString())
                        .setInputResultDelimiter("=")
                        .setResultDelimiter("|")
                        .build();

        ComputeJobResponse response = stub
                .withDeadlineAfter(
                        TIMEOUT, TimeUnit.SECONDS)
                .submitJob(request);

        assertTrue(response.getAccepted());

        assertEquals(
                "5=3,4,5|10=3,4,5,6,8,10",
                Files.readString(output));
    }
}
