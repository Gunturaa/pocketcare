# PocketCare Design Direction (v1.4 Monochrome Editorial + Xiaozhi Mascot)

## Identity
- **Product**: PocketCare (Personal Automation, 3GB/32GB Companion, Native Xiaozhi AI, & Linux Mint Remote)
- **Visual Language**: High-Contrast Monochrome Editorial (inspired by user-supplied reference: crisp Warm Gallery White `#FAF9F6` default + OLED Pitch Black `#09090B` dark mode toggle, bold tight-tracked grotesque headlines, stark inverted contrast hero cards, soft stone containers, and an animated geometric Xiaozhi droplet mascot with expressive capsule eyes).
- **Mascot / Icon**: Geometric ink-droplet character with two expressive capsule eyes (`XiaozhiMascot.kt` and `ic_launcher_foreground.xml`) reacting live to Xiaozhi connection states (`IDLE`, `LISTENING`, `SPEAKING`, `THINKING`, `SLEEPY`) and Xiaozhi server emotions (`happy`, `sad`, `angry`, `surprised`, `wink`).
- **Dials**: `ENERGY 2 / RHYTHM 3 / MOTION 2`
  - `ENERGY 2`: Confident editorial monochrome restraint punctuated by stark black/white inverted cards and the living mascot.
  - `RHYTHM 3`: Varied compositions per screen (mascot greeting + inverted contrast telemetry card on Home, filterable storage breakdown on Storage, live RAM block + app list on RAM, laptop remote deck + finance log on Auto, centerpiece interactive animated Xiaozhi mascot + speech bubbles on Suara).
  - `MOTION 2`: Purposeful mascot animations (organic blink, listening sound rings, speaking bounce, emotional eye morphs) and smooth gauge fills, built purely with Compose Canvas so RAM overhead stays tiny on 3GB/32GB devices.

## Color Palette (Monochrome Core + Minimal Semantic Accents)
### Light Mode (Warm Gallery White, Default)
- **Background**: `#FAF9F6`
- **Card Surface**: `#FFFFFF` (border `#E4E2DC`)
- **Soft Stone Variant**: `#F0EFEA`
- **Inverted Hero Card**: `#111113` with `#FAF9F6` text
- **Primary Text**: `#111113` (18.1:1) | **Secondary Text**: `#5E5E66` (6.3:1)
- **Primary CTA**: `#111113` fill with `#FFFFFF` text
- **Semantic Tags**: Success `#166534` on `#DCFCE7` | Warning `#92400E` on `#FEF3C7` | Danger `#B91C1C` on `#FEE2E2`

### Dark Mode (Pure OLED Black, Toggleable)
- **Background**: `#09090B`
- **Card Surface**: `#161619` (border `#2C2C33`)
- **Elevated Variant**: `#232328`
- **Inverted Hero Card**: `#F5F4F0` with `#111113` text
- **Primary Text**: `#F5F4F0` (18.2:1) | **Secondary Text**: `#A1A1AA` (7.3:1)
- **Primary CTA**: `#F5F4F0` fill with `#111113` text
- **Semantic Tags**: Success `#4ADE80` on `#132F20` | Warning `#FBBF24` on `#33260D` | Danger `#F87171` on `#351618`

## Design Decisions (R-31 One-Line Reasons)
- **Why Monochrome Editorial + Inverted Hero Cards**: Matches the user's supplied visual reference directly while maximizing legibility in both Light and OLED Dark modes.
- **Why Canvas-drawn Animated Xiaozhi Mascot**: Delivers crisp, expressive, emotion-driven character animation requested by the user with zero PNG/Lottie asset bloat.
- **Why radius hierarchy (`24.dp` primary pill CTA, `22.dp` cards, `14.dp` secondary controls, `8.dp` tags)**: Separates primary actions from structural containers cleanly (R-11).
- **Why monospace strictly for live telemetry & 6-digit codes**: Keeps changing MB/GB and Rupiah values aligned while headlines remain editorial grotesque sans-serif.
