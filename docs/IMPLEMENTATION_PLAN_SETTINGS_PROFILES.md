# Implementation Plan: Settings Profiles

## Overview
This document outlines the implementation plan for adding multiple settings profiles to MakeACopy that users can cycle between. This feature would allow users to quickly switch between different scanning configurations optimized for various document types (e.g., receipts, A4 documents, business cards, etc.).

## Current State Analysis

### Existing Settings Infrastructure
- Settings stored in SharedPreferences file: `"export_options"`
- Settings accessed via `Context.getSharedPreferences("export_options", Context.MODE_PRIVATE)`
- Current settings dialog: `CameraOptionsDialogFragment`
- Settings include:
  - `skip_ocr` - Skip OCR processing
  - `skip_cropping` - Skip perspective correction
  - `analysis_enabled` - Show corner detection overlay
  - `accessibility_mode` - Enable accessibility features
  - `show_dimensions` - Display document dimensions
  - `target_width` - Target document width in pixels
  - `target_height` - Target document height in pixels

### UI Elements
- Settings dialog launched from Camera and Export screens
- Options button (`@+id/button_camera_options` and `@+id/button_options`)
- Current UI: Single dialog with checkboxes and text inputs

## Proposed Architecture

### Profile Data Structure
```java
public class ScanProfile {
    public String name;              // Profile name (e.g., "A4 Document", "Receipt")
    public int targetWidth;          // Target document width in pixels
    public int targetHeight;         // Target document height in pixels
    public boolean skipOcr;          // Skip OCR flag
    public boolean skipCropping;     // Skip cropping flag
    public boolean analysisEnabled;  // Corner detection preview
    public boolean showDimensions;   // Show dimensions flag
    
    // Future expansion
    public String colorMode;         // Color/grayscale/BW preference
    public int jpegQuality;          // JPEG quality setting
}
```

### Storage Strategy

#### Option 1: JSON Array in SharedPreferences (Recommended)
**Pros:**
- Simple implementation
- Leverages existing SharedPreferences infrastructure
- Easy migration path from current settings
- Backward compatible

**Cons:**
- SharedPreferences not ideal for complex data
- Manual JSON serialization/deserialization

**Implementation:**
```java
// Store profiles as JSON array
String profilesJson = "[{\"name\":\"Default\",\"targetWidth\":0,...},{...}]";
prefs.edit().putString("scan_profiles", profilesJson).apply();

// Store active profile index
prefs.edit().putInt("active_profile_index", 0).apply();
```

#### Option 2: Room Database
**Pros:**
- Better for complex data models
- Type-safe
- Easy querying and updates
- Scalable for future features

**Cons:**
- Requires adding Room dependency
- More complex initial setup
- Overkill for simple profile management

### UI Design

#### Profile Switcher UI (Two Options)

**Option A: Spinner in Options Dialog**
- Add Spinner at top of `dialog_camera_options.xml`
- List of profile names
- "Edit Profiles..." button to manage profiles

**Option B: Quick Toggle on Main Screens**
- Add profile chip/button to camera and export toolbars
- Tapping cycles through profiles
- Long-press opens profile manager

**Recommendation:** Option A for simplicity, Option B for better UX

#### Profile Manager Dialog
- List of profiles with Edit/Delete/Clone actions
- "Add New Profile" button
- Each profile opens edit dialog with all settings
- Default profile cannot be deleted

### Implementation Phases

#### Phase 1: Core Profile System (2-3 days)
1. Create `ScanProfile` class
2. Create `ProfileManager` utility class
   - `loadProfiles()` - Load from SharedPreferences
   - `saveProfiles()` - Save to SharedPreferences
   - `getActiveProfile()` - Get current active profile
   - `setActiveProfile(index)` - Set active profile
   - `createProfile(name)` - Create new profile
   - `deleteProfile(index)` - Delete profile
3. Migrate existing settings to "Default" profile
4. Update settings readers to use active profile

#### Phase 2: UI Integration (1-2 days)
1. Add profile spinner to `dialog_camera_options.xml`
2. Update `CameraOptionsDialogFragment` to:
   - Populate spinner with profile names
   - Load settings from selected profile
   - Save settings to active profile
3. Add profile switching behavior

#### Phase 3: Profile Management UI (2-3 days)
1. Create `ProfileManagementDialogFragment`
2. Create profile editor dialog
3. Implement add/edit/delete/clone operations
4. Add validation (profile name uniqueness, etc.)

#### Phase 4: Polish & Testing (1-2 days)
1. Add profile import/export (JSON file)
2. Add preset profiles (A4, Letter, Receipt, Business Card)
3. Handle edge cases (deleted active profile, etc.)
4. Write unit tests for ProfileManager
5. UI/UX testing

### Key Implementation Considerations

#### Backward Compatibility
- First launch: Migrate existing settings to "Default" profile
- Check if `scan_profiles` key exists
- If not, create Default profile from current settings

#### Profile Switching Behavior
- When profile is switched:
  1. Save current settings to previously active profile
  2. Load settings from newly selected profile
  3. Update UI to reflect new settings
  4. Persist active profile index

#### Default Profiles
Include preset profiles for common document types:
- **Default** - Current user settings
- **A4 Document** - 2480×3508 px (210×297 mm @ 300 DPI)
- **US Letter** - 2550×3300 px (8.5×11" @ 300 DPI)  
- **Receipt** - 1200×2000 px (typical receipt size)
- **Business Card** - 1050×600 px (3.5×2" @ 300 DPI)

## Complexity Assessment

### Is This Feature "Trivial"?
**No** - This is a **moderate complexity** feature for the following reasons:

1. **Data Model Changes**
   - Need new profile data structure
   - JSON serialization/deserialization logic
   - Migration path for existing settings

2. **UI Changes**
   - New profile switcher UI component
   - Profile management dialog (list, add, edit, delete)
   - Profile editor dialog with all settings

3. **State Management**
   - Active profile tracking
   - Settings synchronization across screens
   - Handle profile switching edge cases

4. **Testing Requirements**
   - Unit tests for ProfileManager
   - UI tests for profile switching
   - Migration testing

**Estimated Effort:** 6-10 days of development work

## Recommendation

Given the moderate complexity, I recommend:

1. **For now:** Document this plan (this file) and defer implementation
2. **Next steps:** Get user feedback on current target size feature first
3. **Future implementation:** If users request profile switching, prioritize based on demand

The current single-profile approach with target document size settings provides significant value without the complexity of profile management. Profile switching can be added as a future enhancement when there's clear user demand.

## Alternative: Lightweight Profile Switching

If a simpler approach is desired, consider:

**Quick Profiles via Target Size Presets**
- Add preset buttons in target size section: "A4", "Letter", "Receipt", "Card"
- Each button fills in width/height fields with preset values
- No profile persistence needed
- Minimal implementation (~1 day)

This gives users quick access to common sizes without full profile management complexity.

## References

- Current settings dialog: `app/src/main/java/de/schliweb/makeacopy/ui/camera/CameraOptionsDialogFragment.java`
- SharedPreferences usage pattern throughout codebase
- FramingEngine integration for target sizes
