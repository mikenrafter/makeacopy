# Technical Summary: Target Document Size Feature

## Overview
This document provides a technical summary of the changes made to implement target document size settings in MakeACopy. This feature allows users to specify expected document dimensions and receive better guidance during scanning, particularly for pitch (distance from camera) adjustments.

**Date:** January 24, 2026  
**Version:** MakeACopy v1.x (based on current codebase)  
**Author:** GitHub Copilot Agent

## Problem Statement

The scanner handles yaw (left-right tilt) and roll (rotation) well through edge detection and alignment. However, users scanning specific document sizes repeatedly wanted:

1. **Better pitch handling** - Consistent output image height for documents of known size
2. **Size visibility** - Display of scanned document dimensions to understand pixel requirements
3. **Configurable targets** - Ability to define expected document width and height

## Solution Architecture

### High-Level Approach

The solution integrates target document dimensions into the existing FramingEngine, which already computes guidance hints based on detected document position and orientation. By providing an expected model height, the engine can:

- Normalize scale calculations against the target size (not arbitrary 70% of frame)
- Provide more accurate MOVE_CLOSER/MOVE_BACK guidance
- Help users achieve consistent output dimensions across multiple scans

### Components Modified

1. **Settings Storage (SharedPreferences)**
   - Added `target_width` (int) - Target document width in pixels
   - Added `target_height` (int) - Target document height in pixels
   - Added `show_dimensions` (boolean) - Toggle for dimension display

2. **Settings UI (CameraOptionsDialogFragment)**
   - Two TextInputEditText fields for width/height entry
   - Checkbox to enable/disable dimension display
   - Persists values to SharedPreferences

3. **Framing Engine Integration (CameraFragment)**
   - Reads target height from preferences
   - Passes as `modelHeightOverride` to FramingEngine.Input
   - Engine uses target height for scale ratio calculations

4. **Dimension Display (ExportFragment)**
   - New TextView (`document_dimensions`) in layout
   - Shows "W × H px" format when enabled
   - Updates on preview render

## Detailed Changes

### 1. String Resources (`app/src/main/res/values/strings.xml`)

Added 5 new string resources:
```xml
<string name="target_doc_size_label">Target document size</string>
<string name="target_doc_width_hint">Width (px, 0=auto)</string>
<string name="target_doc_height_hint">Height (px, 0=auto)</string>
<string name="show_doc_dimensions">Show document dimensions</string>
<string name="doc_dimensions_format">%1$d × %2$d px</string>
```

**Why these strings:**
- Labels explain the feature to users
- Hints clarify that 0 means automatic/disabled
- Format string enables localization

### 2. Camera Options Dialog Layout (`app/src/main/res/layout/dialog_camera_options.xml`)

Added UI elements:
```xml
<!-- Show dimensions checkbox -->
<CheckBox android:id="@+id/dialog_checkbox_show_dimensions" ... />

<!-- Target size section header -->
<TextView text="@string/target_doc_size_label" ... />

<!-- Width and height input fields -->
<LinearLayout orientation="horizontal">
    <TextInputLayout hint="@string/target_doc_width_hint">
        <TextInputEditText android:id="@+id/dialog_input_target_width" 
                          inputType="number" />
    </TextInputLayout>
    <TextInputLayout hint="@string/target_doc_height_hint">
        <TextInputEditText android:id="@+id/dialog_input_target_height" 
                          inputType="number" />
    </TextInputLayout>
</LinearLayout>
```

**Design decisions:**
- TextInputLayout provides Material Design styling
- inputType="number" restricts to numeric entry
- Side-by-side layout (horizontal LinearLayout) saves vertical space
- Placed after existing checkboxes, before share logs button

### 3. Camera Options Dialog Fragment (`CameraOptionsDialogFragment.java`)

#### Added Constants
```java
public static final String BUNDLE_SHOW_DIMENSIONS = "show_dimensions";
public static final String BUNDLE_TARGET_WIDTH = "target_width";
public static final String BUNDLE_TARGET_HEIGHT = "target_height";
```

#### Updated onCreateDialog Method

**Load Settings:**
```java
CheckBox cbShowDimensions = view.findViewById(R.id.dialog_checkbox_show_dimensions);
TextInputEditText etTargetWidth = view.findViewById(R.id.dialog_input_target_width);
TextInputEditText etTargetHeight = view.findViewById(R.id.dialog_input_target_height);

boolean showDimensions = prefs.getBoolean(BUNDLE_SHOW_DIMENSIONS, false);
int targetWidth = prefs.getInt(BUNDLE_TARGET_WIDTH, 0);
int targetHeight = prefs.getInt(BUNDLE_TARGET_HEIGHT, 0);

cbShowDimensions.setChecked(showDimensions);
if (targetWidth > 0) etTargetWidth.setText(String.valueOf(targetWidth));
if (targetHeight > 0) etTargetHeight.setText(String.valueOf(targetHeight));
```

**Save Settings:**
```java
boolean showDimensions = cbShowDimensions.isChecked();

int targetWidth = 0;
int targetHeight = 0;
try {
    String widthStr = etTargetWidth.getText().toString().trim();
    if (!widthStr.isEmpty()) targetWidth = Integer.parseInt(widthStr);
    
    String heightStr = etTargetHeight.getText().toString().trim();
    if (!heightStr.isEmpty()) targetHeight = Integer.parseInt(heightStr);
} catch (NumberFormatException ignored) {}

prefs.edit()
    .putBoolean(BUNDLE_SHOW_DIMENSIONS, showDimensions)
    .putInt(BUNDLE_TARGET_WIDTH, targetWidth)
    .putInt(BUNDLE_TARGET_HEIGHT, targetHeight)
    .apply();
```

**Why this approach:**
- Try-catch protects against invalid input
- Empty/invalid fields default to 0 (auto mode)
- Values persisted immediately on Confirm

### 4. Camera Fragment Integration (`CameraFragment.java`)

Modified framing engine input creation (around line 1551-1568):

```java
// Read target document height from settings (for pitch/scale guidance)
Float targetHeight = null;
try {
    SharedPreferences prefs = 
        requireContext().getSharedPreferences("export_options", Context.MODE_PRIVATE);
    int heightPx = prefs.getInt(CameraOptionsDialogFragment.BUNDLE_TARGET_HEIGHT, 0);
    if (heightPx > 0) {
        targetHeight = (float) heightPx;
    }
} catch (Exception ignored) {}

FramingEngine.Input feIn = new FramingEngine.Input(
    bmp.getWidth(), bmp.getHeight(),
    quad,
    fbRect,
    targetHeight  // New 5th parameter
);
```

**Why target height only:**
- Height is most important for pitch guidance (problem statement)
- Width could be added to FramingEngine.Input if needed for aspect ratio validation
- Using existing `modelHeightOverride` parameter (no FramingEngine changes needed)

**How it improves pitch guidance:**
- FramingEngine compares detected quad height to model height (line 100 in FramingEngine.java)
- Scale ratio = quadHeight / modelHeight
- If scale > 1.20: MOVE_BACK hint
- If scale < 0.85: MOVE_CLOSER hint
- With target height, these thresholds are now relative to known document size

### 5. Export Fragment Layout (`app/src/main/res/layout/fragment_export.xml`)

Added dimension display TextView:

```xml
<TextView
    android:id="@+id/document_dimensions"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:textAlignment="center"
    android:textSize="12sp"
    android:textColor="?android:textColorSecondary"
    android:visibility="gone"
    app:layout_constraintTop_toBottomOf="@id/document_preview"
    app:layout_constraintBottom_toTopOf="@+id/pages_container" />
```

**Layout decisions:**
- Positioned between preview image and pages container
- Center-aligned for balance
- Secondary text color (less prominent than primary UI)
- Small font (12sp) - informational, not primary content
- Initially gone (visibility controlled by setting)

**Why ConstraintLayout constraints changed:**
- document_preview bottom constraint changed from pages_container to document_dimensions
- document_dimensions constrained between preview and pages_container
- Maintains proper spacing when visibility toggles

### 6. Export Fragment Logic (`ExportFragment.java`)

#### Updated renderPreview Method

```java
private void renderPreview(Bitmap source) {
    if (binding == null || source == null) return;
    Context ctx = getContext();
    if (ctx == null) return;
    Bitmap out = BitmapUtils.processForPreview(source, ctx);
    binding.documentPreview.setImageBitmap(out);
    binding.documentPreview.setVisibility(View.VISIBLE);
    
    // Update document dimensions display if enabled in settings
    updateDocumentDimensions(source.getWidth(), source.getHeight());
}
```

#### New updateDocumentDimensions Method

```java
private void updateDocumentDimensions(int width, int height) {
    if (binding == null) return;
    Context ctx = getContext();
    if (ctx == null) return;
    
    SharedPreferences prefs = 
        ctx.getSharedPreferences("export_options", Context.MODE_PRIVATE);
    boolean showDimensions = prefs.getBoolean(
        CameraOptionsDialogFragment.BUNDLE_SHOW_DIMENSIONS, false);
    
    if (showDimensions && width > 0 && height > 0) {
        String dimensionsText = ctx.getString(R.string.doc_dimensions_format, 
                                             width, height);
        binding.documentDimensions.setText(dimensionsText);
        binding.documentDimensions.setVisibility(View.VISIBLE);
    } else {
        binding.documentDimensions.setVisibility(View.GONE);
    }
}
```

**Why separate method:**
- Single responsibility - renderPreview handles bitmap, updateDocumentDimensions handles text
- Can be called independently if needed (e.g., settings change without re-render)
- Easier to test in isolation

**Why check setting on every render:**
- User can change setting in options dialog without leaving export screen
- Ensures display is always synchronized with current preference
- Minimal performance impact (SharedPreferences reads are fast)

## Integration with Existing Systems

### FramingEngine
The FramingEngine already supported model height override via the 5-parameter Input constructor:

```java
public Input(int imageWidth, int imageHeight, PointF[] quad, 
             RectF fallbackRect, Float modelHeightOverride)
```

Our implementation simply:
1. Reads user's target height from preferences
2. Passes it to existing parameter
3. No changes to FramingEngine logic needed

### Settings Architecture
Follows existing patterns:
- All settings in `"export_options"` SharedPreferences file
- Boolean flags use `getBoolean(key, defaultValue)`
- Integer values use `getInt(key, defaultValue)`
- Consistent with existing `skip_ocr`, `analysis_enabled`, etc.

### UI Patterns
Matches existing dialog structure:
- Same dialog fragment (CameraOptionsDialogFragment)
- Similar save/load pattern for all settings
- Fragment result bundle for cross-fragment communication
- Material Design components (TextInputLayout, CheckBox)

## Testing Recommendations

### Unit Tests (Not Yet Implemented)
1. **CameraOptionsDialogFragment**
   - Test saving/loading target dimensions
   - Test invalid input handling (negative, non-numeric)
   - Test default values (0 = auto)

2. **FramingEngine Integration**
   - Test with target height = 0 (auto mode)
   - Test with target height > detected height (MOVE_CLOSER hint)
   - Test with target height < detected height (MOVE_BACK hint)

3. **Dimension Display**
   - Test visibility toggle with show_dimensions setting
   - Test format string with various width/height values
   - Test null/zero width/height handling

### Manual Testing Scenarios
1. **Target Size Flow**
   - Open options → Set target height 3000px → Scan A4 document
   - Verify guidance hints encourage proper distance
   - Check output image height approaches target

2. **Dimension Display**
   - Enable "Show document dimensions"
   - Scan document → Navigate to export
   - Verify dimensions shown under preview
   - Disable setting → Return to export → Verify hidden

3. **Edge Cases**
   - Empty target height field → Should use auto mode
   - Target height = 0 → Should use auto mode
   - Very large target (10000px) → Should not crash
   - Very small target (100px) → Should not crash

## Code Style Compliance

Following Kent Beck principles ("Comments explain WHYs, not whats"):

### Comments Added
```java
// Read target document height from settings (for pitch/scale guidance)
```
**Why:** Explains purpose of reading setting (pitch guidance), not just that we're reading it.

```java
// Update document dimensions display if enabled in settings
```
**Why:** Explains conditional nature, not just that we're updating.

### No "What" Comments
Avoided comments like:
```java
// Parse the width and height from text fields  ❌
// Set the checkbox to checked  ❌
// Call updateDocumentDimensions  ❌
```

These describe what the code does (obvious from reading it) rather than why.

### Method Naming
- `updateDocumentDimensions()` - Clear purpose
- `renderPreview()` - Action-oriented
- Self-documenting code reduces comment need

## Performance Considerations

### SharedPreferences Reads
- Target height read once per framing evaluation (~5-6 FPS)
- Dimension display setting read once per preview render
- SharedPreferences reads are fast (in-memory cache)
- No noticeable performance impact

### UI Updates
- Dimension TextView only updates when preview changes
- Visibility toggle is cheap (View.VISIBLE/GONE)
- No continuous polling or background threads

### Memory
- Two new int fields in SharedPreferences (negligible)
- One new TextView in layout (minimal memory)
- No bitmap copies or heavy objects

## Security & Privacy

### No New Permissions Required
- Feature uses existing camera and storage permissions
- No network access needed
- All data stored locally

### User Data
- Target dimensions are user preferences (not sensitive)
- Actual document dimensions are already stored in CompletedScan
- No new PII or sensitive data collected

### Input Validation
- NumberFormatException caught gracefully
- Invalid inputs default to 0 (safe fallback)
- No SQL injection risk (not using database)
- No file path traversal (not accepting file paths)

## Future Enhancements

### Potential Improvements
1. **Target Size Presets**
   - Quick buttons: "A4" (2480×3508), "Letter" (2550×3300), "Receipt"
   - One-tap to fill width/height fields

2. **Aspect Ratio Lock**
   - Checkbox to lock aspect ratio
   - Filling width auto-calculates height (or vice versa)

3. **DPI Conversion**
   - Allow input in mm/inches + DPI
   - Convert to pixels automatically
   - Example: "210mm × 297mm @ 300 DPI" → 2480 × 3508 px

4. **Target Width Usage**
   - Currently only height is used in FramingEngine
   - Could validate aspect ratio against detected quad
   - Provide LEFT/RIGHT guidance if quad too wide/narrow

5. **Live Dimension Preview**
   - Show detected document size on camera preview
   - Compare to target size in real-time
   - Visual indicator when in range

6. **Settings Profiles**
   - Save multiple target size profiles
   - Quick-switch between "A4", "Receipt", "Business Card"
   - See IMPLEMENTATION_PLAN_SETTINGS_PROFILES.md

## Known Limitations

1. **No Width Utilization**
   - Target width is saved but not used in FramingEngine
   - Only height affects pitch guidance
   - Future enhancement opportunity

2. **Pixel-Only Input**
   - Users must know document size in pixels
   - No DPI-based calculation
   - Could confuse non-technical users

3. **No Validation**
   - No max/min bounds enforced on input
   - Could enter unrealistic values (1px or 100000px)
   - FramingEngine handles gracefully but could warn user

4. **No Auto-Detection**
   - Feature requires manual input
   - Could analyze scan history to suggest common sizes
   - Machine learning could predict document type

5. **Single Target Per Session**
   - If scanning mixed document types, must change setting each time
   - Settings profiles would address this

## Migration & Backward Compatibility

### Existing Installations
- New settings have safe defaults (0 = auto, false = hidden)
- Users who don't set target sizes experience no change
- No data migration needed (no schema changes)
- First-time users see empty fields (opt-in feature)

### Upgrade Path
- Users can enable feature anytime via options dialog
- No forced migration or breaking changes
- Gradual adoption as users discover feature

## Documentation Updates Needed

### User-Facing
1. Update accessibility guides with dimension display feature
2. Add FAQ entry explaining target document size
3. Screenshot of new settings dialog

### Developer-Facing
1. Update TECHNICAL_DOCUMENTATION.md with framing section
2. Document new SharedPreferences keys
3. Add JavaDoc to updateDocumentDimensions method

## Conclusion

This implementation provides a focused solution to the pitch handling problem while maintaining code quality and following existing architectural patterns. The changes are minimal, well-integrated, and backward-compatible.

**Total Lines Changed:** ~150 lines across 6 files  
**New Features:** 3 (target width, target height, show dimensions)  
**Breaking Changes:** 0  
**New Dependencies:** 0

The feature is ready for testing and user feedback. Based on usage patterns, consider implementing preset buttons or profiles as next iteration.
