# PocketCare Design Direction (v1.1 Neo-Brutalism)

## Identity
- **Product**: PocketCare (Personal Automation & 3GB/32GB Storage/RAM Companion)
- **Visual Language**: Neo-Brutalism (stark Warm Cream paper default `#FAF6ED`, pitch-black `2dp` structural borders, hard `4dp` zero-blur offset block shadows, crisp `4dp` corners, Acid Yellow `#FFD23F` primary accent, plus a full Dark Neo-Brutalism toggle).
- **Logo / Icon**: Neo-Brutalist `PC` monogram block in Acid Yellow `#FFD23F` with thick `#111111` border and hard offset shadow (`ic_launcher_foreground.xml`).
- **Dials**: `ENERGY 3 / RHYTHM 3 / MOTION 1`
  - `ENERGY 3`: Unapologetic Neo-Brutalist contrast with chunky ink borders, hard offset shadows, and bold yellow action blocks.
  - `RHYTHM 3`: Distinct block compositions across every screen (yellow-accented hero telemetry panel on Home, segmented storage categories + sticky action bar on Storage, chunky RAM block gauge + app cards on RAM, bold toggle rows + receipt-style transaction cards on Auto).
  - `MOTION 1`: Snappy gauge bar updates only, zero continuous loops or heavy blur effects, keeping 3GB RAM devices responsive.

## Color Palette (2 Core Neutrals + 1 Primary Accent + Semantic Stamps)
### Light Neo-Brutalism (Default)
- **Background**: `#FAF6ED` (Warm Paper Cream)
- **Surface**: `#FFFFFF` (Stark White block)
- **Surface Variant**: `#EFE7D3` (Warm Kraft inset)
- **Border & Hard Shadow**: `#111111` (Pitch Ink)
- **Primary Text**: `#111111` (Contrast 17.4:1 on `#FAF6ED`)
- **Secondary Text**: `#3F3D38` (Contrast 10.6:1 on `#FFFFFF`)
- **Primary Accent (Acid Yellow)**: `#FFD23F` (Text on accent `#111111`, contrast 13.5:1)
- **Accent Text (Cobalt Ink)**: `#1446A0` (Contrast 8.7:1 on `#FFFFFF`)
- **Semantic Stamps (Black ink `#111111` on solid fill with `1.5dp` ink border)**:
  - Success fill `#7BF1A8` (14.2:1) / text `#0E5A2F` (8.3:1)
  - Warning fill `#FFD23F` (13.5:1) / text `#7A4B00` (7.2:1)
  - Danger fill `#FF6B6B` (6.9:1) / text `#B01E26` (6.4:1)

### Dark Neo-Brutalism (Toggleable)
- **Background**: `#141417` (Deep Matte Ink)
- **Surface**: `#1F1F24` (Elevated Charcoal Block)
- **Surface Variant**: `#2B2B32` (Inset Dark Block)
- **Border**: `#F5F2EB` (Stark Chalk Ink `2dp`)
- **Hard Shadow**: `#000000` (Deep solid offset block; hero uses `#FFD23F` accent offset)
- **Primary Text**: `#F5F2EB` (Contrast > 15:1)
- **Secondary Text**: `#C4C0B6` (Contrast > 9:1)
- **Primary Accent**: `#FFD23F` (Text on accent `#111111`, contrast 13.5:1; accent text on dark `#FFD23F`, contrast 11.7:1)
- **Semantic Text on Dark**: Success `#7BF1A8`, Warning `#FFD23F`, Danger `#FF7A7A`

## Design Decisions (R-31 One-Line Reasons)
- **Why Neo-Brutalism with zero blur shadows**: Delivers unmistakable bold visual character requested by the user while using zero GPU blur passes on 3GB/32GB hardware.
- **Why Light Cream default + Dark toggle**: Neo-Brutalism reads sharpest on warm paper with black ink borders, while keeping a full high-contrast Dark toggle for night use.
- **Why solid-fill semantic stamps with `#111111` text**: Matches Neo-Brutalist print aesthetics and guarantees > 6.9:1 WCAG AA contrast in both Light and Dark modes.
- **Why `4.dp` corners and `2.dp` borders**: Replaces generic soft rounded cards with structured, poster-like geometry.
- **Why tabular monospace for numbers only**: Aligns live MB/GB and Rupiah telemetry figures cleanly inside chunky gauge cards.
