"""CPU regression check of the mini player shader. Requires skia-python and numpy on the host."""
import pathlib
import statistics
import time

import numpy as np
import skia


def check(width, height):
    src = next(pathlib.Path("app/src/main").rglob("MiniLens.kt")).read_text().split('"""')[1]
    effect = skia.RuntimeEffect.MakeForShader(src)
    builder = skia.RuntimeShaderBuilder(effect)
    builder.setUniform("bounds", (float(width), float(height)))
    gradient = skia.GradientShader.MakeLinear(
        [(0, 0), (0, height)], [skia.ColorBLACK, skia.ColorWHITE])
    builder.setChild("backdrop", gradient)
    surface = skia.Surface(width, height)
    canvas = surface.getCanvas()
    frames = []
    for strength in (0.0, 0.085, 0.16):
        builder.setUniform("strength", strength)
        paint = skia.Paint(Shader=builder.makeShader())
        times = []
        for _ in range(110):
            start = time.perf_counter_ns()
            canvas.drawPaint(paint)
            times.append((time.perf_counter_ns() - start) / 1e6)
        frames.append(surface.makeImageSnapshot().toarray())
        print(width, height, strength, "CPU ms p50/p95", statistics.median(times[10:]), sorted(times[10:])[94])
    for frame in frames:
        assert np.all(frame[:, :, 3] == 255)
        mid = (height // 2, width // 2)
        assert np.array_equal(frame[mid], frames[0][mid])
    assert frames[0][1, width // 2, 0] < frames[1][1, width // 2, 0] < frames[2][1, width // 2, 0]


if __name__ == "__main__":
    for size in [(320, 56), (1080, 180)]:
        check(*size)
