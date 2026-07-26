/*
 * Copyright 2025 Christian Kierdorf
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 */
package de.schliweb.makeacopy.ui.crop;

import static org.junit.Assert.*;
import org.junit.Test;

public class CropPrefsHelperMigrationTest {
    @Test public void migrate_none_givesPerp() {
        assertEquals(EdgeAdjustmentMode.PERP_RAIL_SCALE,
            CropPrefsHelper.migrateEdgeLengthLockName("NONE"));
    }
    @Test public void migrate_lockHorizontal_givesPerp() {
        assertEquals(EdgeAdjustmentMode.PERP_RAIL_SCALE,
            CropPrefsHelper.migrateEdgeLengthLockName("LOCK_HORIZONTAL"));
    }
    @Test public void migrate_lockVertical_givesPerp() {
        assertEquals(EdgeAdjustmentMode.PERP_RAIL_SCALE,
            CropPrefsHelper.migrateEdgeLengthLockName("LOCK_VERTICAL"));
    }
    @Test public void migrate_freeform_givesFree() {
        assertEquals(EdgeAdjustmentMode.FREE,
            CropPrefsHelper.migrateEdgeLengthLockName("FREEFORM"));
    }
    @Test public void migrate_null_givesPerp() {
        assertEquals(EdgeAdjustmentMode.PERP_RAIL_SCALE,
            CropPrefsHelper.migrateEdgeLengthLockName(null));
    }
    @Test public void migrate_unknown_givesPerp() {
        assertEquals(EdgeAdjustmentMode.PERP_RAIL_SCALE,
            CropPrefsHelper.migrateEdgeLengthLockName("GARBAGE"));
    }
}
