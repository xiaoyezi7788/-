package com.harmony.medsched;

import com.harmony.medsched.dto.SchedulingPolicyCompareDto;
import com.harmony.medsched.service.SchedulingPolicyService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SchedulingPolicyServiceTest {

    private final SchedulingPolicyService service = new SchedulingPolicyService();

    @Test
    void dynamicSequenceShouldMatchFixedWhenPolicyIsTwoToOne() {
        service.updatePolicy(2, 1);

        SchedulingPolicyCompareDto result = service.compareWithFixedPolicy(20, 20, 12);

        assertEquals(result.fixedSequence(), result.dynamicSequence());
        assertEquals(8, result.dynamicInitialServed());
        assertEquals(4, result.dynamicReturnServed());
    }

    @Test
    void dynamicSequenceShouldFavorReturnWhenReturnWeightIsHigher() {
        service.updatePolicy(1, 3);

        SchedulingPolicyCompareDto result = service.compareWithFixedPolicy(20, 20, 12);

        assertTrue(result.dynamicReturnServed() > result.dynamicInitialServed());
        assertEquals("R", result.dynamicSequence().get(0));
    }

    @Test
    void compareShouldFallbackWhenOneQueueIsEmpty() {
        service.updatePolicy(3, 2);

        SchedulingPolicyCompareDto result = service.compareWithFixedPolicy(5, 0, 8);

        assertEquals(5, result.dynamicSequence().size());
        assertTrue(result.dynamicSequence().stream().allMatch("I"::equals));
        assertEquals(5, result.dynamicInitialServed());
        assertEquals(0, result.dynamicReturnServed());
    }
}
