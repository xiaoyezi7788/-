package com.harmony.medsched.dto;

import java.util.List;

public record SchedulingPolicyCompareDto(
        int initialCount,
        int returnCount,
        int initialWeight,
        int returnWeight,
        int steps,
        List<String> fixedSequence,
        List<String> dynamicSequence,
        int fixedInitialServed,
        int fixedReturnServed,
        int dynamicInitialServed,
        int dynamicReturnServed
) {
}
