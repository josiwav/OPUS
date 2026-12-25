"""Check the ported refraction shaders with Skia CPU (skia-python and numpy)."""
import pathlib
import re

import numpy as np
import skia


def shader_source(name):
    path = next(pathlib.Path("app/src/main").rglob("backdrop/internal/Shaders.kt"))
    text = path.read_text()

    def extract(identifier):
        return re.search(rf'\b{identifier}\s*=\s*"""(.*?)"""', text, re.S)[1]

    return extract(name).replace("$RoundedRectSDF", extract("RoundedRectSDF"))


def render(builder, chromatic_aberration):
    builder.setUniform("chromaticAberration", chromatic_aberration)
    surface = skia.Surface(320, 56)
    surface.getCanvas().drawPaint(skia.Paint(Shader=builder.makeShader()))
    return surface.makeImageSnapshot().toarray()


if __name__ == "__main__":
    effect = skia.RuntimeEffect.MakeForShader(shader_source("RoundedRectRefractionWithDispersionShaderString"))
    builder = skia.RuntimeShaderBuilder(effect)
    builder.setUniform("size", (320.0, 56.0))
    builder.setUniform("offset", (0.0, 0.0))
    builder.setUniform("cornerRadii", (28.0,) * 4)
    builder.setUniform("refractionHeight", 24.0)
    builder.setUniform("depthEffect", 1.0)
    builder.setChild("content", skia.GradientShader.MakeLinear(
        [(0, 0), (320, 56)], [skia.ColorBLACK, skia.ColorWHITE]))
    builder.setUniform("refractionAmount", 0.0)
    original = render(builder, 0.0)
    builder.setUniform("refractionAmount", -24.0)
    refracted = render(builder, 0.0)
    dispersed = render(builder, 1.0)
    assert np.all(dispersed[28, 160] == original[28, 160])
    assert np.any(refracted[:, :, :3] != original[:, :, :3])
    assert np.any(dispersed[:, :, :3] != refracted[:, :, :3])
    assert np.all(dispersed[:, :, 3] >= 254)
    print("Backdrop SkSL compiled. The lens preserved the center and refracted and dispersed the edges.")
