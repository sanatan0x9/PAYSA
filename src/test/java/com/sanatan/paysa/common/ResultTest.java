package com.sanatan.paysa.common;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ResultTest {

    @Test
    void successTransformsViaMapAndFlatMap() {
        Result<Integer, String> res = Result.<Integer, String>ok(10)
                .map(v -> v * 2)
                .flatMap(v -> Result.ok(v + 5));

        assertTrue(res.isSuccess());
        assertEquals(25, res.getOrThrow());
    }

    @Test
    void failureShortCircuitsChain() {
        Result<Integer, String> res = Result.<Integer, String>err("INSUFFICIENT_FUNDS")
                .map(v -> v * 2)
                .flatMap(v -> Result.ok(v + 5));

        assertTrue(res.isFailure());
        assertEquals("INSUFFICIENT_FUNDS", res.getErrorOrThrow());
        assertEquals("err:INSUFFICIENT_FUNDS", res.fold(v -> "ok:" + v, e -> "err:" + e));
    }
}
