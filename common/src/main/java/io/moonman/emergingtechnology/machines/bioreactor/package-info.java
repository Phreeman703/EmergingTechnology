/**
 * Whole-package nullness marking: io.moonman.emergingtechnology.machines.bioreactor is null-marked, so parameters,
 * returns and fields are non-null by default; nullable spots carry
 * {@link org.jspecify.annotations.Nullable} explicitly. Matches the vanilla
 * 26.2 annotation set (jspecify), keeping our flows into vanilla API
 * null-checkable.
 */
@NullMarked
package io.moonman.emergingtechnology.machines.bioreactor;

import org.jspecify.annotations.NullMarked;
