package net.gamatron.ujr.platform.ffm;

import org.junit.jupiter.api.Test;

import static java.lang.foreign.ValueLayout.*;
import static org.junit.jupiter.api.Assertions.assertEquals;

class ScratchTest {
    @Test void nestedCallbackPreservesOuterArgumentsAndStatus() {
        try (var outer = Scratch.acquire()) {
            var args = outer.allocate(JAVA_LONG);
            var status = outer.status();
            args.set(JAVA_LONG, 0, 17);
            status.set(JAVA_LONG, 0, 23);
            try (var callback = Scratch.acquire()) {
                callback.allocate(JAVA_LONG).set(JAVA_LONG, 0, 42);
                callback.status().set(JAVA_LONG, 0, 1);
            }
            assertEquals(17, args.get(JAVA_LONG, 0));
            assertEquals(23, status.get(JAVA_LONG, 0));
        }
        try (var next = Scratch.acquire()) {
            assertEquals(0, next.allocate(JAVA_LONG).get(JAVA_LONG, 0));
            assertEquals(0, next.status().get(JAVA_LONG, 0));
        }
    }
}
