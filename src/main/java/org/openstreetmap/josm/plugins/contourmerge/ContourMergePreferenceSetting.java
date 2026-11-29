package org.openstreetmap.josm.plugins.contourmerge;

import org.openstreetmap.josm.gui.preferences.DefaultTabPreferenceSetting;
import org.openstreetmap.josm.gui.preferences.PreferenceTabbedPane;
import org.openstreetmap.josm.tools.GBC;

import javax.swing.*;
import java.awt.*;

import static org.openstreetmap.josm.tools.I18n.tr;

/**
 * The preferences tab of the <tt>contourmerge</tt> plugin.
 */
public class ContourMergePreferenceSetting extends DefaultTabPreferenceSetting {

    private final JCheckBox cbClearSelectionAfterMerge = new JCheckBox(
        tr("Deselect nodes after merging contours"));
    private final JCheckBox cbClearSelectionOnExit = new JCheckBox(
        tr("Deselect nodes when leaving the contour merge mode"));

    public ContourMergePreferenceSetting() {
        super(
            "mapmode/contourmerge",
            tr("Contour Merge"),
            tr("Settings for the contour merge plugin")
        );
    }

    @Override
    public void addGui(PreferenceTabbedPane gui) {
        cbClearSelectionAfterMerge.setToolTipText(tr(
            "If checked, the selected nodes (orange crosses) are deselected "
            + "after a successful merge"));
        cbClearSelectionAfterMerge.setSelected(
            ContourMergePreferences.CLEAR_SELECTION_AFTER_MERGE.get());

        cbClearSelectionOnExit.setToolTipText(tr(
            "If checked, the selected nodes (orange crosses) are deselected "
            + "when you switch to another map mode"));
        cbClearSelectionOnExit.setSelected(
            ContourMergePreferences.CLEAR_SELECTION_ON_EXIT.get());

        final JPanel panel = new JPanel(new GridBagLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(5, 5, 5, 5));
        panel.add(cbClearSelectionAfterMerge, GBC.eol());
        panel.add(cbClearSelectionOnExit, GBC.eol());
        panel.add(new JLabel(tr(
            "Hint: press Escape in contour merge mode to deselect all nodes.")),
            GBC.eol().insets(0, 10, 0, 0));
        panel.add(Box.createVerticalGlue(), GBC.eol().fill(GBC.BOTH));
        createPreferenceTabWithScrollPane(gui, panel);
    }

    @Override
    public boolean ok() {
        ContourMergePreferences.CLEAR_SELECTION_AFTER_MERGE.put(
            cbClearSelectionAfterMerge.isSelected());
        ContourMergePreferences.CLEAR_SELECTION_ON_EXIT.put(
            cbClearSelectionOnExit.isSelected());
        return false; // no restart required
    }
}
