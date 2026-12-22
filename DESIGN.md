# PocketCare Design Direction

## Identity
- **Product**: PocketCare (Personal Automation & 3GB/32GB Storage/RAM Companion)
- **Visual Language**: Obsidian & Warm Sand (precision instrument utility, calm dark default with full Light Alabaster toggle)
- **Logo / Icon**: Minimalist geometric monogram `PC` inside a chamfered obsidian square with a warm sand frame (`ic_launcher_foreground.xml`).
- **Dials**: `ENERGY 2 / RHYTHM 2 / MOTION 1`
  - `ENERGY 2`: Confident high-contrast hierarchy with a single warm sand focal accent, never noisy neon.
  - `RHYTHM 2`: Distinct compositions per screen (hero telemetry meter on Home, categorized storage breakdown on Storage, live memory rail + app list on RAM, modular switches + activity log on Auto).
  - `MOTION 1`: Snappy, lightweight state transitions only (no continuous loops or heavy animations, preserving battery and RAM on 3GB/32GB devices).

## Color Palette (2 Core Neutrals + 1 Accent + Semantic States)
### Dark Mode (Obsidian, Default)
- **Background**: `#0D0F12` (Deep Obsidian, reduces glare and saves OLED power)
- **Surface**: `#161A20` (Elevated charcoal card surface)
- **Surface Variant**: `#1E242D` (Interactive containers, chips, input fields)
- **Border / Hairline**: `#2A313D` (Crisp 1dp structural divider instead of heavy drop shadows)
- **Primary Text**: `#F3F1EC` (Warm off-white, contrast > 14:1 on `#0D0F12`)
- **Secondary Text**: `#9EA6B2` (Muted slate, contrast > 6.5:1 on `#161A20`)
- **Accent (Warm Sand Gold)**: `#D6A860` (Primary CTA, active indicator, focal highlight; text on accent uses `#111317` for > 8:1 contrast)
- **Semantic**: Success `#4ADE80` / `#22A06B`, Warning `#E9A23B`, Danger `#E56B6F`

### Light Mode (Warm Alabaster, Toggleable)
- **Background**: `#F6F4EF` (Warm Alabaster paper tone, avoids sterile pure white)
- **Surface**: `#FFFFFF` (Clean card plane)
- **Surface Variant**: `#ECE8DF` (Subtle inset controls)
- **Border / Hairline**: `#DCD6CA` (Crisp structural edge)
- **Primary Text**: `#16181D` (Deep ink, contrast > 15:1)
- **Secondary Text**: `#555C68` (Slate ink, contrast > 6.2:1)
- **Accent (Deep Warm Amber)**: `#7D5317` (WCAG AA compliant on light surfaces and tinted tags, contrast > 5.7:1; text on accent `#FFFFFF`)
- **Semantic**: Success `#16653D`, Warning `#8A5208`, Danger `#A62C33`

## Typography & Radius Decisions
- **Typography**: System `SansSerif` (Roboto on Android) paired with `FontFamily.Monospace` strictly for live telemetry numbers (MB/GB, Rupiah figures, timestamps) so figures align cleanly during updates without loading heavy custom font assets (keeping APK under 6 MB).
- **Border Radius Hierarchy**:
  - Primary containers & hero cards: `18.dp`
  - Secondary list rows & inputs: `12.dp`
  - Primary action buttons: `12.dp` (deliberately structured, not uniform pills)
  - Status badges / tags: `6.dp`
- **Elevation**: Flat hairline borders (`1.dp`) instead of soft floating shadows, keeping GPU overdraw minimal on entry-level GPUs.
- **Touch Targets**: All interactive buttons, switches, and navigation items enforce a minimum `48.dp` touch target (exceeding 44px WCAG/Android accessibility guidelines).

## Design Decisions (R-31 One-Line Reasons)
- **Why Obsidian & Warm Sand**: Gives a refined hardware-instrument character distinct from generic blue-purple utilities while staying legible in both dark and light themes.
- **Why tabular monospace for numbers only**: Keeps live RAM, storage, and Rupiah values aligned when updating without making headings look like a fake terminal.
- **Why 1dp hairlines instead of shadows**: Establishes clear visual grouping while eliminating shadow blur overdraw on 3GB RAM devices.
- **Why 4 bottom destinations (`Home`, `Storage`, `RAM`, `Auto`)**: Maps 1:1 to the four daily workflows without hiding primary features inside a hamburger drawer.
- **Why real empty/loading/error states**: Every screen reads live device telemetry or SQLite records and never displays invented statistics.
