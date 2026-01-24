# TODO List for MakeACopy

## Current Sprint: Target Document Size Feature

### Completed ✅
- [x] Add target document width/height settings to SharedPreferences
- [x] Create UI inputs in CameraOptionsDialogFragment
- [x] Integrate target height into FramingEngine for pitch guidance
- [x] Add dimension display toggle checkbox
- [x] Display scanned document dimensions in ExportFragment
- [x] Add string resources for new UI elements
- [x] Write IMPLEMENTATION_PLAN_SETTINGS_PROFILES.md
- [x] Write TECHNICAL_SUMMARY.md

### In Progress 🚧
- [ ] Test build process and fix any compilation errors
- [ ] Manual testing with various document sizes
- [ ] Verify UI layout on different screen sizes
- [ ] Test with different Android versions (if CI available)

### Pending 📋
- [ ] Add preset buttons for common document sizes (A4, Letter, Receipt, Business Card)
- [ ] Add input validation for target width/height (min/max bounds)
- [ ] Update user-facing documentation with screenshots
- [ ] Add JavaDoc comments to new methods
- [ ] Consider DPI-based size input (alternative to pixels)
- [ ] Evaluate target width usage in FramingEngine

## Phase 2: Settings Profiles (Future)

### Analysis Required
- [ ] Gather user feedback on single target size vs. profiles need
- [ ] Prototype profile switcher UI mockups
- [ ] Define profile data model and storage strategy
- [ ] Estimate development effort

### Implementation (If Approved)
- [ ] Create ScanProfile class
- [ ] Implement ProfileManager utility
- [ ] Add profile switcher UI component
- [ ] Create profile management dialog
- [ ] Add preset profiles (A4, Letter, Receipt, etc.)
- [ ] Write unit tests for profile system
- [ ] Update documentation

## Code Quality & Testing

### Testing
- [ ] Write unit tests for CameraOptionsDialogFragment settings
- [ ] Test FramingEngine with various target heights
- [ ] Test dimension display visibility logic
- [ ] Add UI tests for settings dialog interaction
- [ ] Test edge cases (invalid input, extreme values)

### Code Review
- [ ] Review for Kent Beck style compliance
- [ ] Ensure all comments explain "why" not "what"
- [ ] Check for security vulnerabilities
- [ ] Verify backward compatibility

### Documentation
- [ ] Update TECHNICAL_DOCUMENTATION.md with framing section
- [ ] Document new SharedPreferences keys
- [ ] Add accessibility documentation for dimension display
- [ ] Create FAQ entry for target document size feature
- [ ] Take screenshots of new UI for user guides

## Technical Debt

### Known Issues
- [ ] Target width is saved but not utilized in FramingEngine
- [ ] No input validation on target dimension fields
- [ ] No DPI-based size calculator
- [ ] Dimension display not dynamically updated on setting change (requires re-render)
- [ ] Build system dependency resolution needed

### Improvements
- [ ] Add aspect ratio lock checkbox
- [ ] Show live detected size on camera preview
- [ ] Auto-suggest target sizes based on scan history
- [ ] Add undo/redo for target size changes
- [ ] Implement keyboard shortcuts for power users

## Long-Term Enhancements

### ML & AI Features
- [ ] Auto-detect document type (A4, Receipt, Business Card)
- [ ] Suggest target sizes based on detected type
- [ ] Machine learning for optimal framing guidance
- [ ] Smart crop based on document content

### UX Improvements
- [ ] Quick-access toolbar for common settings
- [ ] Batch scanning with consistent target size
- [ ] Template system for recurring document types
- [ ] Cloud sync for settings (optional, privacy-respecting)

### Accessibility
- [ ] Voice commands for target size adjustment
- [ ] Audio feedback for dimension display
- [ ] High contrast mode for dimension text
- [ ] Screen reader optimization

## Open Questions

- Should target width be used for horizontal guidance hints?
- Should we validate aspect ratio against common document types?
- Do users want DPI-based input or pixel-based is sufficient?
- Is a single target size sufficient or do users need profiles?
- Should we add visual indicators on camera preview showing target vs. detected size?

## Nice to Have (Low Priority)

- [ ] Export/import settings as JSON file
- [ ] QR code for sharing settings between devices
- [ ] Animated tutorial for target size feature
- [ ] Statistics dashboard (most common document sizes scanned)
- [ ] Integration with external measuring apps

## Blocked / Waiting

- [ ] User feedback on current implementation
- [ ] Decision on settings profiles implementation
- [ ] Build environment setup for testing
- [ ] CI/CD pipeline for automated testing

---

**Last Updated:** January 24, 2026  
**Maintained By:** Project Contributors  
**Priority Legend:** 🔴 Critical | 🟡 Important | 🟢 Nice to Have
