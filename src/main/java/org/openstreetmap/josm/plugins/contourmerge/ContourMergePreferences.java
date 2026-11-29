package org.openstreetmap.josm.plugins.contourmerge;

import org.openstreetmap.josm.data.preferences.BooleanProperty;

/**
 * Preferences of the <tt>contourmerge</tt> plugin.
 */
public final class ContourMergePreferences {

    private ContourMergePreferences() {}

    /**
     * If true, the nodes selected in contour merge mode are deselected
     * after a successful merge.
     */
    public static final BooleanProperty CLEAR_SELECTION_AFTER_MERGE =
        new BooleanProperty("contourmerge.clear-selection-after-merge", true);

    /**
     * If true, the nodes selected in contour merge mode are deselected
     * when the user leaves contour merge mode.
     */
    public static final BooleanProperty CLEAR_SELECTION_ON_EXIT =
        new BooleanProperty("contourmerge.clear-selection-on-exit", true);
}
