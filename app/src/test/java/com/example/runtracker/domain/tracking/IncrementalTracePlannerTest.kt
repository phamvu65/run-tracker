package com.example.runtracker.domain.tracking

import com.example.runtracker.domain.model.GeoPoint
import org.junit.Assert.assertEquals
import org.junit.Test

class IncrementalTracePlannerTest {

    private fun pt(index: Int) = GeoPoint(10.0 + index * 0.0001, 106.0)

    @Test
    fun emptyOrSinglePointTransitions() {
        assertEquals(TracePatch.NoChange, IncrementalTracePlanner.plan(emptyList(), emptyList()))
        assertEquals(TracePatch.NoChange, IncrementalTracePlanner.plan(emptyList(), listOf(pt(0))))
        assertEquals(TracePatch.NoChange, IncrementalTracePlanner.plan(listOf(pt(0)), listOf(pt(1))))
        assertEquals(TracePatch.Clear, IncrementalTracePlanner.plan(listOf(pt(0), pt(1)), emptyList()))
        assertEquals(TracePatch.Clear, IncrementalTracePlanner.plan(listOf(pt(0), pt(1)), listOf(pt(0))))
    }

    @Test
    fun initialRouteUsesReplace() {
        val route = listOf(pt(0), pt(1), pt(2))
        assertEquals(TracePatch.Replace(route), IncrementalTracePlanner.plan(emptyList(), route))
        assertEquals(TracePatch.Replace(route), IncrementalTracePlanner.plan(listOf(pt(0)), route))
    }

    @Test
    fun identicalReferenceOrEqualCopyReturnsNoChange() {
        val route = listOf(pt(0), pt(1), pt(2))
        assertEquals(TracePatch.NoChange, IncrementalTracePlanner.plan(route, route))
        assertEquals(TracePatch.NoChange, IncrementalTracePlanner.plan(route, route.toList()))
    }

    @Test
    fun appendingOneOrMultiplePointsReturnsAppendDelta() {
        val prev = listOf(pt(0), pt(1), pt(2))
        val nextOne = prev + pt(3)
        val nextBatch = prev + listOf(pt(3), pt(4), pt(5))

        assertEquals(TracePatch.Append(listOf(pt(3))), IncrementalTracePlanner.plan(prev, nextOne))
        assertEquals(
            TracePatch.Append(listOf(pt(3), pt(4), pt(5))),
            IncrementalTracePlanner.plan(prev, nextBatch),
        )
    }

    @Test
    fun shrinkingOrModifiedPrefixFallsBackToReplace() {
        val prev = listOf(pt(0), pt(1), pt(2), pt(3))
        val shorter = listOf(pt(0), pt(1), pt(2))
        val differentStart = listOf(pt(9), pt(1), pt(2), pt(3), pt(4))
        val differentMiddle = listOf(pt(0), pt(9), pt(2), pt(3), pt(4))
        val differentEnd = listOf(pt(0), pt(1), pt(2), pt(9), pt(4))

        assertEquals(TracePatch.Replace(shorter), IncrementalTracePlanner.plan(prev, shorter))
        assertEquals(TracePatch.Replace(differentStart), IncrementalTracePlanner.plan(prev, differentStart))
        assertEquals(TracePatch.Replace(differentMiddle), IncrementalTracePlanner.plan(prev, differentMiddle))
        assertEquals(TracePatch.Replace(differentEnd), IncrementalTracePlanner.plan(prev, differentEnd))
    }
}
