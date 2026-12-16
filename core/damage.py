"""Simulated damage. Useful for a first check; real crumpled paper is the real test."""
import io

import numpy as np
from PIL import Image, ImageFilter


def photo_tilt(img, rng, amount=0.07):
    w, h = img.size
    j = lambda s: rng.uniform(0, amount) * s
    quad = (-j(w), -j(h), -j(w), h + j(h), w + j(w), h + j(h), w + j(w), -j(h))
    return img.transform((w, h), Image.Transform.QUAD, quad, Image.Resampling.BICUBIC, fillcolor="#9a8f80")


def crease(img, rng, folds=10, depth=14):
    """Bend the page along random folds and shade each one."""
    a = np.asarray(img).astype(np.float32)
    h, w = a.shape[:2]
    yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
    shift_x, shift_y, light = np.zeros((h, w)), np.zeros((h, w)), np.ones((h, w))
    for _ in range(folds):
        angle = rng.uniform(0, np.pi)
        dist = (xx - rng.uniform(0, w)) * np.cos(angle) + (yy - rng.uniform(0, h)) * np.sin(angle)
        bump = np.exp(-np.abs(dist) / rng.uniform(40, 130))
        push = rng.uniform(-depth, depth)
        shift_x += push * bump * np.cos(angle)
        shift_y += push * bump * np.sin(angle)
        light -= rng.uniform(0.05, 0.35) * bump * np.sign(dist)
    xs = np.clip(xx + shift_x, 0, w - 1).astype(int)
    ys = np.clip(yy + shift_y, 0, h - 1).astype(int)
    return Image.fromarray(np.clip(a[ys, xs] * np.clip(light, .35, 1.25)[..., None], 0, 255).astype(np.uint8))


def whatsapp_like(img, longest=1280, quality=45):
    img = img.copy()
    img.thumbnail((longest, longest))
    data = io.BytesIO()
    img.convert("RGB").save(data, "JPEG", quality=quality)
    return Image.open(data).convert("RGB")


def keep_half(img, rng):
    w, h = img.size
    return img.crop([(0, 0, w // 2, h), (w // 2, 0, w, h), (0, 0, w, h // 2), (0, h // 2, w, h)][rng.integers(4)])


def photocopy(img, rng, times=2):
    for _ in range(times):
        a = np.asarray(img.convert("L").filter(ImageFilter.GaussianBlur(2.2))).astype(np.float32)
        a = (a - 128) * 1.7 + 138 + rng.normal(0, 14, a.shape)
        img = Image.fromarray(np.clip(a, 0, 255).astype(np.uint8)).convert("RGB")
    return img
