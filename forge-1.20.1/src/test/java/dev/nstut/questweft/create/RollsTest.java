package dev.nstut.questweft.create;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RollsTest {
    @Test void requireSameOutputAndConsumeOnce() {
        Rolls<String,String> rolls = new Rolls<>();
        String result = new String("gear");
        rolls.remember(result, "assembly");
        assertNull(rolls.consume(new String("gear")));
        assertEquals("assembly", rolls.consume(result));
        assertNull(rolls.consume(result));
    }

    @Test void evictsOldUncommittedResults() {
        Rolls<Object,Integer> rolls = new Rolls<>();
        Object[] outputs = new Object[129];
        for (int i = 0; i < outputs.length; i++) rolls.remember(outputs[i] = new Object(), i);
        assertNull(rolls.consume(outputs[0]));
        assertEquals(Integer.valueOf(128), rolls.consume(outputs[128]));
        assertEquals(Integer.valueOf(1), rolls.consume(outputs[1]));
    }
}
