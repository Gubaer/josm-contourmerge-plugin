package org.openstreetmap.josm.plugins.contourmerge;

import org.openstreetmap.josm.actions.mapmode.MapMode;
import org.openstreetmap.josm.command.Command;
import org.openstreetmap.josm.data.UndoRedoHandler;
import org.openstreetmap.josm.data.osm.*;
import org.openstreetmap.josm.gui.MainApplication;
import org.openstreetmap.josm.gui.MapFrame;
import org.openstreetmap.josm.gui.MapView;
import org.openstreetmap.josm.gui.help.HelpUtil;
import org.openstreetmap.josm.gui.layer.Layer;
import org.openstreetmap.josm.gui.layer.OsmDataLayer;
import org.openstreetmap.josm.gui.util.KeyPressReleaseListener;
import org.openstreetmap.josm.tools.ImageProvider;
import org.openstreetmap.josm.tools.Shortcut;

import java.awt.*;
import java.awt.dnd.DragSource;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.logging.Logger;

import static org.openstreetmap.josm.tools.I18n.tr;

/**
 * ContourMergeMode is the {@link MapMode} for merging the contours of
 * two areas.
 */
public class ContourMergeMode extends MapMode
        implements KeyPressReleaseListener {

    @SuppressWarnings("unused")
    static private final Logger logger =
        Logger.getLogger(ContourMergeMode.class.getName());

    private Collection<OsmPrimitive> selection;

    @SuppressWarnings("unused")
    public ContourMergeMode(MapFrame mapFrame) {
        super(
            tr("Contour Merge"),  // name
            "contourmerge",       // icon name
            tr("Merge the contour of an area with the contour of "
                    + "another area"), // tooltip
            Shortcut.registerShortcut("contourmerge:activate",
                    tr("Contour Merge: Activate Mode"),
                    KeyEvent.VK_B,
                    Shortcut.NONE // don't assign an action group, let the
                                  // user assign it in the preferences
            ),
            Cursor.getPredefinedCursor(Cursor.DEFAULT_CURSOR)
        );
        putValue("help", HelpUtil.ht("Plugin/ContourMerge"));
    }

    protected MapView getMapView(){
        return MainApplication.getMap().mapView;
    }

    protected Optional<ContourMergeModel> getActiveModel() {
        return ContourMergePlugin.getModelManager().getActiveModel();
    }

    @Override
    public void enterMode() {
        super.enterMode();
        getMapView().addMouseListener(this);
        getMapView().addMouseMotionListener(this);
        MainApplication.getMap().keyDetector.addKeyListener(this);
        ContourMergePlugin.setEnabled(true);
        getActiveModel().ifPresent(model -> {
            model.reset();
            /*
             * Remember the current selection and clear it; otherwise the
             * rendered selection might interfere with our understanding of
             * "selected" nodes and way slices in this map mode.
             */
            selection = new ArrayList<>(
                model.getLayer().data.getSelected()
            );
            model.getLayer().data.clearSelection();
        });
    }

    @Override
    public void exitMode() {
        super.exitMode();
        getMapView().removeMouseListener(this);
        getMapView().removeMouseMotionListener(this);
        MainApplication.getMap().keyDetector.removeKeyListener(this);
        ContourMergePlugin.setEnabled(false);
        getActiveModel().ifPresent(model -> {
            model.reset();
            if (ContourMergePreferences.CLEAR_SELECTION_ON_EXIT.get()) {
                model.deselectAllNodes();
            }
            /*
             * Restore the last selection, but remove primitives from the
             * selection which are not in the dataset anymore.
             */
            DataSet ds = model.getLayer().data;
            selection.removeIf(p -> ds.getPrimitiveById(p) == null);
            model.getLayer().data.setSelected(selection);
            selection = null;
        });
    }

    @Override
    public boolean layerIsSupported(Layer l) {
        return l instanceof OsmDataLayer;
    }

    @Override
    public void mouseReleased(MouseEvent e) {
        if (! ContourMergePlugin.isEnabled()) return;
        onDrop(e.getPoint());
    }

    @Override
    public void mousePressed(MouseEvent e) {
        if (! ContourMergePlugin.isEnabled()) return;
        getActiveModel().ifPresent(model -> onStartDrag(e.getPoint()));
    }

    @Override
    public void mouseClicked(MouseEvent e) {
        if (! ContourMergePlugin.isEnabled()) return;
        if (e.getButton() != MouseEvent.BUTTON1) return;
        getActiveModel().ifPresent(model -> {
            List<Node> candidates = getMapView().getNearestNodes(e.getPoint(),
                    OsmPrimitive::isSelectable);
            if (!candidates.isEmpty()){
                if (!ContourMergeModel.getFilteredList(
                        candidates.get(0).getReferrers(),
                        Way.class).isEmpty()) {
                    /*
                     * clicked on a node which isn't isolated ? => toggle its
                     * selected state
                     */
                    model.toggleSelected(candidates.get(0));
                }
            }
            getMapView().repaint();
        });
    }

    protected void showHelpText(String text){
        MainApplication.getMap().statusLine.setHelpText(text);
    }

    @Override
    public void mouseMoved(MouseEvent e) {
        if (! ContourMergePlugin.isEnabled()) return;
        getActiveModel().ifPresent(model -> {
            if (e.getButton() != MouseEvent.NOBUTTON) return;
            List<Node> candidates = getMapView().getNearestNodes(e.getPoint(),
                    OsmPrimitive::isSelectable);
            showHelpText("");
            if (candidates.isEmpty()){
                model.setFeedbackNode(null);
                IWaySegment<Node, Way> ws = getMapView().getNearestWaySegment(e.getPoint(),
                        OsmPrimitive::isSelectable);
                if (ws == null){
                    getMapView().setCursor(Cursor.getDefaultCursor());
                    model.setDragStartFeedbackWaySegment(null);
                } else {
                    showHelpText(tr("Drag/drop: drag the way segment and drop "
                            + "it on a target segment"));
                    getMapView().setCursor(Cursor.getPredefinedCursor(
                            Cursor.MOVE_CURSOR));
                    model.setDragStartFeedbackWaySegment(ws);
                }
            } else {
                if (model.isSelected(candidates.get(0))) {
                    showHelpText(tr("Left-Click: deselect node"));
                    getMapView().setCursor(ImageProvider.getCursor("normal",
                            "contourmerge_deselect_node"));
                } else {
                    if (ContourMergeModel.getFilteredList(
                            candidates.get(0).getReferrers(),
                            Way.class).isEmpty()) {
                        showHelpText(tr("Can''t select an isolated node"));
                        getMapView().setCursor(DragSource.DefaultMoveNoDrop);
                    } else {
                        showHelpText(tr("Left-Click: select node"));
                        getMapView().setCursor(ImageProvider.getCursor("normal",
                            "contourmerge_select_node"));
                    }
                }
                model.setFeedbackNode(candidates.get(0));
            }
            MainApplication.getMap().mapView.repaint();
        });
    }

    /* ----------------------------------------------------------------------*/
    /* interface KeyPressReleaseListener                                     */
    /* --------------------------------------------------------------------- */
    @Override
    public void doKeyPressed(KeyEvent e) {
        if (! ContourMergePlugin.isEnabled()) return;
        if (e.getKeyCode() != KeyEvent.VK_ESCAPE) return;
        getActiveModel().ifPresent(model -> {
            model.deselectAllNodes();
            getMapView().repaint();
        });
    }

    @Override
    public void doKeyReleased(KeyEvent e) {/* ignore */}

    @Override
    public void mouseEntered(MouseEvent e) {/* ignore */}
    @Override
    public void mouseExited(MouseEvent e) {/* ignore */}

    @Override
    public void mouseDragged(MouseEvent e) {
        onStepDrag(e.getPoint());
    }

    /* ----------------------------------------------------------------------*/
    /* drag and drop                                                         */
    /* --------------------------------------------------------------------- */
    protected Point dragStart = null;

    protected void onStartDrag(Point start) {
        getActiveModel().ifPresent(model -> {
            IWaySegment<Node, Way> ws = getMapView().getNearestWaySegment(start,
                    OsmPrimitive::isSelectable);
            if (ws != null && model.isWaySegmentDragable(ws)) {
                this.dragStart = start;
                getMapView().setCursor(Cursor.getPredefinedCursor(
                     Cursor.MOVE_CURSOR));
                showHelpText(tr(
                    "Drag the way segment and drop it on a target segment"));
                model.setDragOffset(new Point(0,0));
                model.setDragStartFeedbackWaySegment(ws);
                model.setDropFeedbackSegment(null);
            }
        });
    }

    protected void onStepDrag(Point current){
        if (dragStart == null) return;  // drag initiated outside of map view ?
        final IWaySegment<Node, Way> ws = getMapView().getNearestWaySegment(current,
                OsmPrimitive::isSelectable);
        final boolean isPotentialDropTarget = getActiveModel()
                .filter(model -> model.isPotentialDropTarget(ws))
                .isPresent();
        IWaySegment<Node, Way> newDropTargetFeedbackSegment;
        if (ws == null){
            /*
             * mouse pointer isn't close to another way, continue dragging
             */
            getMapView().setCursor(Cursor.getPredefinedCursor(
                Cursor.MOVE_CURSOR));
            showHelpText(tr(
                "Drag the way segment and drop it on a target segment"));
            newDropTargetFeedbackSegment = null;
        } else if (!isPotentialDropTarget) {
            /*
             * mouse pointer is close to a way segment which isn't part of
             * a potential target way slice
             */
            getMapView().setCursor(DragSource.DefaultLinkNoDrop);
            showHelpText(tr(
                "Drag the way segment and drop it on a target segment"
            ));
            newDropTargetFeedbackSegment = null;
        } else {
            /*
             * mouse pointer is close to a way segment which is part of a
             * potential target way slice
             */
            getMapView().setCursor(DragSource.DefaultLinkDrop);
            showHelpText(tr("Drop to align to the target segment"));
            newDropTargetFeedbackSegment = ws;
        }
        final Point offset = new Point(
            current.x - dragStart.x,
            current.y - dragStart.y
        );
        getActiveModel().ifPresent(model -> {
            model.setDragOffset(offset);
            model.setDropFeedbackSegment(newDropTargetFeedbackSegment);
        });
        MainApplication.getMap().mapView.repaint();
    }

    protected void onDrop(Point target){
        if (dragStart == null) return;  // drag initiated outside of map view ?
        final IWaySegment<Node, Way> ws = getMapView().getNearestWaySegment(target,
                OsmPrimitive::isSelectable);
        getActiveModel().ifPresent(model -> {
            if (model.isPotentialDropTarget(ws)){
                /*
                 * Merge the way slice given by the drag source onto the way
                 * slice given by the drop target.
                 */
                getMapView().setCursor(Cursor.getDefaultCursor());
                final Command cmd = model.buildContourAlignCommand();
                if (cmd != null){
                    UndoRedoHandler.getInstance().add(cmd);
                    if (ContourMergePreferences.CLEAR_SELECTION_AFTER_MERGE
                            .get()) {
                        model.deselectAllNodes();
                    }
                }
            }

            /*
             * Reset the drag state
             */
            getMapView().setCursor(Cursor.getDefaultCursor());
            showHelpText(tr("Left-Click: on node to select/unselect; "
                    + "Drag: drag way slice"));
            this.dragStart = null;
            model.setDragStartFeedbackWaySegment(null);
            model.setDropFeedbackSegment(null);
            model.setDragOffset(null);
            MainApplication.getMap().mapView.repaint();
        });
    }
}
