package cn.yizhuang.app.data

/** Remove only near-white background connected to an edge, preserving enclosed white fabric. */
object CutoutRules {
    fun removeWhiteEdgeBackground(pixels: IntArray, width: Int, height: Int): IntArray {
        require(width > 0 && height > 0 && pixels.size == width * height)
        val output = pixels.copyOf()
        val visited = BooleanArray(output.size)
        val queue = IntArray(output.size)
        var start = 0; var end = 0
        fun enqueue(index: Int) {
            if (visited[index]) return
            visited[index] = true
            val p = output[index]
            val r = (p ushr 16) and 255; val g = (p ushr 8) and 255; val b = p and 255
            if ((p ushr 24) < 20 || (minOf(r, g, b) > 225 && maxOf(r, g, b) - minOf(r, g, b) < 20)) queue[end++] = index
        }
        for (x in 0 until width) { enqueue(x); enqueue((height - 1) * width + x) }
        for (y in 0 until height) { enqueue(y * width); enqueue(y * width + width - 1) }
        while (start < end) {
            val i = queue[start++]; output[i] = output[i] and 0x00FFFFFF
            val x = i % width; val y = i / width
            if (x > 0) enqueue(i - 1)
            if (x < width - 1) enqueue(i + 1)
            if (y > 0) enqueue(i - width)
            if (y < height - 1) enqueue(i + width)
        }
        return output
    }
}
