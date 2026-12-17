package com.example.runtracker.domain.tracking

import com.example.runtracker.domain.model.GeoPoint

/**
 * Phép cập nhật tối thiểu từ tuyến đã vẽ sang tuyến mới trên bản đồ trực tiếp.
 * Thuần Kotlin trong tầng domain để kiểm thử đơn vị trên JVM.
 */
sealed interface TracePatch {
    /** Tuyến không thay đổi, không cần cập nhật polyline. */
    data object NoChange : TracePatch

    /** Tuyến mới chưa đủ 2 điểm để vẽ đoạn thẳng -> xóa polyline hiện tại. */
    data object Clear : TracePatch

    /** Tuyến mới giữ nguyên tiền tố và chỉ nối thêm điểm vào cuối. */
    data class Append(val newPoints: List<GeoPoint>) : TracePatch

    /** Cần dựng lại toàn bộ polyline (khởi tạo, đổi phiên, thu nhỏ hoặc thay đổi tiền tố). */
    data class Replace(val points: List<GeoPoint>) : TracePatch
}

object IncrementalTracePlanner {

    fun plan(previous: List<GeoPoint>, next: List<GeoPoint>): TracePatch {
        if (next.size < 2) {
            return if (previous.size < 2) TracePatch.NoChange else TracePatch.Clear
        }
        if (previous.size < 2 || next.size < previous.size) {
            return TracePatch.Replace(next)
        }
        if (previous === next) {
            return TracePatch.NoChange
        }
        if (!hasMatchingPrefix(previous, next)) {
            return TracePatch.Replace(next)
        }
        return if (next.size == previous.size) {
            TracePatch.NoChange
        } else {
            TracePatch.Append(next.subList(previous.size, next.size))
        }
    }

    private fun hasMatchingPrefix(previous: List<GeoPoint>, next: List<GeoPoint>): Boolean {
        val lastIdx = previous.lastIndex
        // Fail-fast O(1) ở hai đầu mút trước khi kiểm tra toàn bộ tiền tố.
        if (previous[0] != next[0] || previous[lastIdx] != next[lastIdx]) {
            return false
        }
        for (i in 1 until lastIdx) {
            if (previous[i] != next[i]) return false
        }
        return true
    }
}
