# FirstAid Companion — Google AI Studio Build Package

This package contains the implementation prompt, functionality specification, Figma export manifest, and a Windows PowerShell downloader for the exported Figma layouts.

## Files
- `01_GOOGLE_AI_STUDIO_BUILD_PROMPT.md` — main native Android implementation prompt.
- `02_FUNCTIONAL_SPECIFICATION.md` — screen-by-screen functionality and behavior.
- `03_FIGMA_EXPORT_MANIFEST.md` — Figma source, all 16 screen IDs, and direct PNG/PDF export URLs.
- `04_DOWNLOAD_FIGMA_EXPORTS.ps1` — downloads the 16 PNG exports and the full-page PDF, then creates `FirstAid_Companion_Design_Exports.zip` locally.

## Figma source
https://www.figma.com/design/WLL4u5CswdMABLVAzaHB3K

## Full 16-screen PDF export
https://www.figma.com/api/mcp/asset/a68497f9-0be5-4a6b-9726-f82cb3b4421f.pdf

The Figma export URLs are temporary. Run the PowerShell downloader soon after downloading this package. It creates a local folder containing the 16 PNG files and the PDF, then creates a ZIP of those actual exported files.

## Google AI Studio use
1. Open the existing FirstAid Companion project.
2. Start with `01_GOOGLE_AI_STUDIO_BUILD_PROMPT.md`.
3. Attach the exported PDF and/or the 16 PNGs created by the downloader.
4. Keep the Figma file as the editable source of truth.
5. Run the prompts in stages; do not ask the builder to claim tests it has not run.

This package is a design/build handoff. It is not an APK and does not claim the native Android app has already been built.
