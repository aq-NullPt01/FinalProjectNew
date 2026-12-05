
package project.process;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Represents integer input stored directly in memory.
 */
public class InMemoryInputSource implements InputSource {

    private final List<Integer> values;

    public InMemoryInputSource(List<Integer> values) {

        Objects.requireNonNull(
                values, "Input values cannot be null");

        List<Integer> copy = new ArrayList<>(values);

        for (Integer value : copy) {

            Objects.requireNonNull(
                    value, "Input integer cannot be null");
        }

        this.values = Collections.unmodifiableList(copy);
    }

    @Override
    public String getLocation() {

        return "memory";
    }

    public List<Integer> getValues() {

        return values;
    }
}
