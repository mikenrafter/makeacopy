# UI Changes Summary

## Camera Options Dialog

The settings dialog accessible from the Camera and Export screens now includes:

### New UI Elements:

1. **Show Document Dimensions Checkbox**
   - Location: Below "Accessibility mode" checkbox
   - Function: Toggles display of document dimensions in export view
   - Default: Unchecked (off)

2. **Target Document Size Section**
   - Header: "Target document size" (bold, 14sp)
   - Two input fields side-by-side:
     
     **Width Field:**
     - Hint: "Width (px, 0=auto)"
     - Input type: Numeric
     - Purpose: Target document width in pixels
     - 0 or empty = automatic sizing
     
     **Height Field:**
     - Hint: "Height (px, 0=auto)"
     - Input type: Numeric
     - Purpose: Target document height for pitch guidance
     - 0 or empty = automatic sizing

### Dialog Layout Structure:
```
┌─────────────────────────────────────┐
│  Camera Options                     │
├─────────────────────────────────────┤
│  ☐ Skip OCR (export only)          │
│  ☐ Skip cropping                   │
│  ☐ Preview corner detection        │
│  ☐ Accessibility mode               │
│  ☐ Show document dimensions      ← NEW
│                                     │
│  Target document size            ← NEW
│  ┌────────────┐  ┌────────────┐     │
│  │ Width (px) │  │ Height (px)│     │
│  │ 0=auto     │  │ 0=auto     │     │
│  └────────────┘  └────────────┘     │
│                                     │
│  [ Share logs ]                     │
├─────────────────────────────────────┤
│        [Cancel]    [Confirm]        │
└─────────────────────────────────────┘
```

## Export Screen

### New UI Element:

**Document Dimensions Display**
- Location: Between document preview image and pages container
- Format: "W × H px" (e.g., "2480 × 3508 px")
- Visibility: Only shown when "Show document dimensions" is enabled
- Style:
  - Center-aligned
  - 12sp font size
  - Secondary text color (subtle)
  - Positioned below preview, above page list

### Export Screen Layout:
```
┌─────────────────────────────────────┐
│  Document ready for export          │
├─────────────────────────────────────┤
│                                     │
│        ┌─────────────────┐          │
│        │                 │          │
│        │   PREVIEW       │          │
│        │     IMAGE       │          │
│        │                 │          │
│        └─────────────────┘          │
│                                     │
│       2480 × 3508 px           ← NEW
│       (only if enabled)             │
│                                     │
├─────────────────────────────────────┤
│  Pages (2)                          │
│  [ Page thumbnails... ]             │
├─────────────────────────────────────┤
│  [⚙] [+] [🗑️] [📚]                  │
│  [ Export ] [ Share ]               │
└─────────────────────────────────────┘
```

## User Flow

### Setting Target Document Size:

1. User opens Camera or Export screen
2. Taps Options button (⚙ icon)
3. Dialog opens showing all settings
4. User scrolls to "Target document size" section
5. Enters desired width and/or height in pixels
   - Example: 2480 for width, 3508 for height (A4 @ 300 DPI)
   - Can leave blank or enter 0 for automatic sizing
6. Optionally checks "Show document dimensions"
7. Taps Confirm
8. Settings are saved to SharedPreferences

### Using Target Size During Scanning:

1. With target height set (e.g., 3000px)
2. Camera captures frame and detects document
3. FramingEngine compares detected height to target
4. If detected height < 85% of target:
   - Guidance hint: "MOVE_CLOSER"
   - User moves phone closer to document
5. If detected height > 120% of target:
   - Guidance hint: "MOVE_BACK"
   - User moves phone farther from document
6. When in optimal range:
   - Guidance hint: "OK"
   - User captures image
7. Output image height will be closer to target

### Viewing Document Dimensions:

1. User scans document
2. Navigates to Export screen
3. If "Show document dimensions" was enabled:
   - Sees "W × H px" text below preview
   - Example: "2480 × 3508 px"
4. User now knows exact pixel dimensions of scanned document
5. Can adjust target size if needed for next scan

## Common Use Cases

### Use Case 1: Receipt Scanner
```
User scans receipts regularly (typically ~1200 × 2000 px)
1. Sets target: Width=1200, Height=2000
2. Enables dimension display
3. Scans receipt
4. Camera guides to optimal distance
5. Export shows: "1200 × 2000 px"
6. Consistent output across all receipt scans
```

### Use Case 2: A4 Document Scanner
```
User digitizes A4 papers (210mm × 297mm @ 300 DPI = 2480 × 3508 px)
1. Sets target: Width=2480, Height=3508
2. Enables dimension display
3. Scans each page
4. All pages have consistent size
5. Perfect for creating uniform PDFs
```

### Use Case 3: Business Card Scanner
```
User collects business cards (3.5" × 2" @ 300 DPI = 1050 × 600 px)
1. Sets target: Width=1050, Height=600
2. Enables dimension display
3. Scans each card
4. Consistent sizing for database/CRM import
```

## Benefits

1. **Consistent Output**
   - All scans of same document type have similar dimensions
   - Easier batch processing and PDF creation

2. **Better Framing**
   - Camera guides user to optimal distance
   - Reduces need for manual cropping/resizing

3. **Size Awareness**
   - Users learn actual pixel requirements for their documents
   - Can optimize target sizes over time

4. **Professional Results**
   - Uniform document sets look more professional
   - Better for archiving and document management

## Technical Notes

- Target width is saved but not yet used in framing guidance (future enhancement)
- Only height affects pitch (distance) guidance currently
- Dimension display updates whenever preview is rendered
- Settings persist across app restarts
- No impact on users who don't use the feature (defaults to auto)

## Accessibility

- All new fields have proper labels
- CheckBox is keyboard/screen reader accessible
- TextInputEditText supports assistive technologies
- Dimension display can be read by screen readers when visible
- No visual-only indicators (text-based guidance)
