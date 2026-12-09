package dev.materialshare.common;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Optional;
import java.util.Random;
import org.junit.jupiter.api.Test;

class PartsTest {
    private static byte[] data(int n) {
        byte[] b = new byte[n];
        new Random(n).nextBytes(b);
        return b;
    }

    @Test
    void splitsAndPutsTogetherInAnyOrder() {
        byte[] whole = data(Parts.SIZE * 2 + 123);
        List<byte[]> pieces = Parts.split(whole);
        assertEquals(3, pieces.size());
        Parts parts = new Parts();
        assertTrue(parts.add(new Parts.Part("a:project", 1, 2, 3, pieces.get(2))).isEmpty());
        assertTrue(parts.add(new Parts.Part("a:project", 1, 0, 3, pieces.get(0))).isEmpty());
        assertTrue(parts.add(new Parts.Part("a:project", 1, 0, 3, pieces.get(0))).isEmpty()); // twice: counted once
        Optional<byte[]> done = parts.add(new Parts.Part("a:project", 1, 1, 3, pieces.get(1)));
        assertTrue(done.isPresent());
        assertArrayEquals(whole, done.get());
    }

    @Test
    void twoPacketsAtOnceStayApart() {
        byte[] a = data(Parts.SIZE + 5);
        byte[] b = data(Parts.SIZE + 9);
        List<byte[]> pa = Parts.split(a);
        List<byte[]> pb = Parts.split(b);
        Parts parts = new Parts();
        parts.add(new Parts.Part("a:project", 1, 0, 2, pa.get(0)));
        parts.add(new Parts.Part("a:project", 2, 0, 2, pb.get(0)));
        assertArrayEquals(b, parts.add(new Parts.Part("a:project", 2, 1, 2, pb.get(1))).orElseThrow());
        assertArrayEquals(a, parts.add(new Parts.Part("a:project", 1, 1, 2, pa.get(1))).orElseThrow());
    }

    @Test
    void refusesWhatCannotBeRight() {
        Parts parts = new Parts();
        assertTrue(parts.add(new Parts.Part("a:x", 1, 3, 3, new byte[1])).isEmpty());
        assertTrue(parts.add(new Parts.Part("a:x", 1, 0, Parts.MAX_COUNT + 1, new byte[1])).isEmpty());
        assertTrue(parts.add(new Parts.Part("a:x", 1, 0, 2, new byte[Parts.SIZE + 1])).isEmpty());
        assertTrue(Parts.split(new byte[Parts.SIZE * Parts.MAX_COUNT + 1]).isEmpty());
        assertEquals(Parts.MAX_COUNT, Parts.split(new byte[Parts.SIZE * Parts.MAX_COUNT]).size());
    }

    @Test
    void dropsTheOldestWhenTooManyAreOpen() {
        Parts parts = new Parts();
        for (int id = 0; id <= Parts.MAX_PENDING; id++) {
            parts.add(new Parts.Part("a:x", id, 0, 2, new byte[] {1}));
        }
        // the first one was dropped: its second piece alone does not finish it
        assertTrue(parts.add(new Parts.Part("a:x", 0, 1, 2, new byte[] {2})).isEmpty());
        assertArrayEquals(new byte[] {1, 2}, parts.add(new Parts.Part("a:x", Parts.MAX_PENDING, 1, 2, new byte[] {2})).orElseThrow());
    }
}
