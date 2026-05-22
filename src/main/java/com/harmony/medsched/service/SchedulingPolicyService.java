package com.harmony.medsched.service;

import com.harmony.medsched.dto.SchedulingPolicyDto;
import com.harmony.medsched.dto.SchedulingPolicyCompareDto;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

@Service
public class SchedulingPolicyService {

    private final AtomicInteger initialWeight = new AtomicInteger(2);
    private final AtomicInteger returnWeight = new AtomicInteger(1);

    public SchedulingPolicyDto getPolicy() {
        return new SchedulingPolicyDto(initialWeight.get(), returnWeight.get());
    }

    public SchedulingPolicyDto updatePolicy(int newInitialWeight, int newReturnWeight) {
        initialWeight.set(newInitialWeight);
        returnWeight.set(newReturnWeight);
        return getPolicy();
    }

    public SchedulingPolicyCompareDto compareWithFixedPolicy(int initialCount, int returnCount, int steps) {
        int safeInitial = Math.max(0, initialCount);
        int safeReturn = Math.max(0, returnCount);
        int safeSteps = Math.max(1, steps);

        SequenceResult fixed = buildFixedSequence(safeInitial, safeReturn, safeSteps);
        SequenceResult dynamic = buildDynamicSequence(
                safeInitial,
                safeReturn,
                safeSteps,
                initialWeight.get(),
                returnWeight.get()
        );

        return new SchedulingPolicyCompareDto(
                safeInitial,
                safeReturn,
                initialWeight.get(),
                returnWeight.get(),
                safeSteps,
                fixed.sequence,
                dynamic.sequence,
                fixed.initialServed,
                fixed.returnServed,
                dynamic.initialServed,
                dynamic.returnServed
        );
    }

    private SequenceResult buildFixedSequence(int initialCount, int returnCount, int steps) {
        int iLeft = initialCount;
        int rLeft = returnCount;
        int slot = 0;
        int iServed = 0;
        int rServed = 0;
        List<String> sequence = new ArrayList<>();

        while (sequence.size() < steps && (iLeft > 0 || rLeft > 0)) {
            boolean preferReturn = slot == 2;
            String pick;
            if (preferReturn) {
                pick = pickType(iLeft, rLeft, "R");
            } else {
                pick = pickType(iLeft, rLeft, "I");
            }

            if ("I".equals(pick)) {
                iLeft--;
                iServed++;
            } else {
                rLeft--;
                rServed++;
            }
            sequence.add(pick);
            slot = (slot + 1) % 3;
        }
        return new SequenceResult(sequence, iServed, rServed);
    }

    private SequenceResult buildDynamicSequence(int initialCount, int returnCount, int steps, int iWeight, int rWeight) {
        int iLeft = initialCount;
        int rLeft = returnCount;
        int iServed = 0;
        int rServed = 0;
        List<String> sequence = new ArrayList<>();

        while (sequence.size() < steps && (iLeft > 0 || rLeft > 0)) {
            String pick;
            if (iLeft == 0) {
                pick = "R";
            } else if (rLeft == 0) {
                pick = "I";
            } else {
                double iScore = (iServed + 1.0) / iWeight;
                double rScore = (rServed + 1.0) / rWeight;
                pick = iScore <= rScore ? "I" : "R";
            }

            if ("I".equals(pick)) {
                iLeft--;
                iServed++;
            } else {
                rLeft--;
                rServed++;
            }
            sequence.add(pick);
        }
        return new SequenceResult(sequence, iServed, rServed);
    }

    private String pickType(int iLeft, int rLeft, String preferred) {
        if ("R".equals(preferred)) {
            if (rLeft > 0) return "R";
            return "I";
        }
        if (iLeft > 0) return "I";
        return "R";
    }

    private record SequenceResult(List<String> sequence, int initialServed, int returnServed) {
    }
}
