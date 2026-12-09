#!/usr/bin/env python3
"""
將角色 PNG 或 SVG 圖片轉換為 `com.voc2048.neiloumei.render.skins` 像素皮膚類別。
Converts a PNG or SVG character image into a Kotlin `PetSkin` pixel-art class.

用法 / Usage:
  python tools/generate_skin_from_image.py path/to/character.png --id fang_custom --name 自訂角色
  python tools/generate_skin_from_image.py path/to/character.svg --id fang_custom --name 自訂角色

依賴 / Dependencies:
  pip install pillow cairosvg
"""

from __future__ import annotations

import argparse
import io
import re
from pathlib import Path


def load_rgba_image(input_path: Path):
    try:
        from PIL import Image
    except ImportError as exc:
        raise SystemExit("請先安裝 Pillow：pip install pillow") from exc

    suffix = input_path.suffix.lower()
    if suffix == ".svg":
        try:
            import cairosvg
            png_bytes = cairosvg.svg2png(url=str(input_path), output_width=256, output_height=256)
            return Image.open(io.BytesIO(png_bytes)).convert("RGBA")
        except ImportError as exc:
            raise SystemExit(
                "處理 .svg 需要 cairosvg（pip install cairosvg），或請先匯出為 .png 再執行本腳本。"
            ) from exc
    return Image.open(input_path).convert("RGBA")


def to_camel_class_name(raw_id: str) -> str:
    parts = [p for p in re.split(r"[^a-zA-Z0-9]+", raw_id) if p]
    base = "".join(p[:1].upper() + p[1:] for p in parts) or "Custom"
    return base if base.endswith("Skin") else f"{base}Skin"


def build_kotlin_skin(img, skin_id: str, display_name: str, class_name: str) -> str:
    from PIL import Image

    # 裁切透明邊界並縮放到 26x28 像素網格（對齊 64x64 鍋內角色區）
    bbox = img.getbbox()
    if bbox:
        img = img.crop(bbox)
    grid_w, grid_h = 26, 28
    resized = img.resize((grid_w, grid_h), Image.Resampling.NEAREST)

    rect_lines: list[str] = []
    for gy in range(grid_h):
        gx = 0
        while gx < grid_w:
            r, g, b, a = resized.getpixel((gx, gy))
            if a < 64:
                gx += 1
                continue
            hex_color = f"0xFF{r:02X}{g:02X}{b:02X}"
            run_w = 1
            while gx + run_w < grid_w:
                nr, ng, nb, na = resized.getpixel((gx + run_w, gy))
                if na >= 64 and (nr, ng, nb) == (r, g, b):
                    run_w += 1
                else:
                    break
            dx = gx - 2  # 對齊 x0 - 2..x0 + 23
            dy = gy - 4  # 對齊 y0 - 4..y0 + 23
            if run_w == 1:
                rect_lines.append(f"        dot(ox + {dx}, oy + {dy}, Color({hex_color}))")
            else:
                rect_lines.append(f"        rect(ox + {dx}, oy + {dy}, {run_w}, 1, Color({hex_color}))")
            gx += run_w

    body = "\n".join(rect_lines) if rect_lines else "        // Empty image"
    return f'''package com.voc2048.neiloumei.render.skins

import androidx.compose.ui.graphics.Color

/**
 * 由 tools/generate_skin_from_image.py 自動生成之角色皮膚：{display_name}。
 * 請將 `{class_name}` 加入 `PetSkinRegistry.allSkins`。
 */
internal object {class_name} : PetSkin {{
    override val id: String = "{skin_id}"
    override val displayName: String = "{display_name}"

    override fun PixelGridScope.drawCharacter(ctx: CharacterRenderContext) {{
        val ox = ctx.x0
        val oy = ctx.y0 + ctx.squashDown
{body}
    }}
}}
'''


def main() -> None:
    parser = argparse.ArgumentParser(description="Generate Kotlin PetSkin from PNG or SVG")
    parser.add_argument("image", type=Path, help="Input .png or .svg path")
    parser.add_argument("--id", required=True, help="Unique skin id (e.g. fang_custom)")
    parser.add_argument("--name", required=True, help="Display name (e.g. 新團團)")
    parser.add_argument("--class-name", default=None, help="Optional Kotlin object name")
    parser.add_argument(
        "--out-dir",
        type=Path,
        default=Path(__file__).resolve().parent.parent
        / "shared/src/commonMain/kotlin/com/voc2048/neiloumei/render/skins",
        help="Output skins package directory",
    )
    args = parser.parse_args()

    if not args.image.exists():
        raise SystemExit(f"找不到圖片檔案：{args.image}")

    class_name = args.class_name or to_camel_class_name(args.id)
    img = load_rgba_image(args.image)
    kt_source = build_kotlin_skin(img, args.id, args.name, class_name)

    args.out_dir.mkdir(parents=True, exist_ok=True)
    out_file = args.out_dir / f"{class_name}.kt"
    out_file.write_text(kt_source, encoding="utf-8")
    print(f"已生成：{out_file}")
    print(f"請將 `{class_name}` 加入 PetSkinRegistry.kt 的 `allSkins` 清單。")


if __name__ == "__main__":
    main()
