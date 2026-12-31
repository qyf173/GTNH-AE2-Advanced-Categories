package dev.gtnh.aecategories.client.layout;

/** 原生 AE2 坐标映射。每次从原生 GUI 读取基准值，不累加上次映射结果。 */
public final class TerminalCoordinateMap {
    private TerminalCoordinateMap() {}
    public static final class NativeMetrics {
        public final int guiLeft,guiTop,offsetRepoX,offsetRepoY;
        public final int viewCellBaseX,viewCellBaseY,scrollbarBaseX;
        public NativeMetrics(int guiLeft,int guiTop,int offsetRepoX,int offsetRepoY,
                int viewCellBaseX,int viewCellBaseY,int scrollbarBaseX) {
            this.guiLeft=guiLeft;this.guiTop=guiTop;this.offsetRepoX=offsetRepoX;
            this.offsetRepoY=offsetRepoY;this.viewCellBaseX=viewCellBaseX;
            this.viewCellBaseY=viewCellBaseY;this.scrollbarBaseX=scrollbarBaseX;
        }
    }
    public static final class Mapped {
        public final int nativeScreenLeft,nativeScreenTop,totalNativeShiftX;
        public final int typeFilterScreenX,settingsScreenX,craftingStatusTabScreenX,pinButtonScreenX;
        public final int searchFieldScreenX,searchFieldScreenY,inventoryGridScreenX,inventoryGridScreenY;
        public final int viewCellScreenX,viewCellScreenY,nativeScrollbarBaseX;
        private Mapped(int left,int top,int shift,int type,int settings,int craft,int pin,
                int searchX,int searchY,int gridX,int gridY,int cellX,int cellY,int scrollbarBase) {
            nativeScreenLeft=left;nativeScreenTop=top;totalNativeShiftX=shift;
            typeFilterScreenX=type;settingsScreenX=settings;craftingStatusTabScreenX=craft;
            pinButtonScreenX=pin;searchFieldScreenX=searchX;searchFieldScreenY=searchY;
            inventoryGridScreenX=gridX;inventoryGridScreenY=gridY;
            viewCellScreenX=cellX;viewCellScreenY=cellY;nativeScrollbarBaseX=scrollbarBase;
        }
    }
    public static Mapped map(TerminalLayout.Result layout,NativeMetrics base) {
        int bodyLeft=layout.nativeBodyRect.x,shift=bodyLeft-base.guiLeft,top=layout.nativeBodyRect.y;
        return new Mapped(bodyLeft,top,shift,bodyLeft-36,bodyLeft-18,bodyLeft+170,bodyLeft+178,
                bodyLeft+base.offsetRepoX+71,top+4,bodyLeft+base.offsetRepoX,top+base.offsetRepoY,
                bodyLeft+base.viewCellBaseX,top+base.viewCellBaseY,base.scrollbarBaseX);
    }
    public static int scrollbarInExpandedGui(TerminalLayout.Result layout,NativeMetrics base) {
        return layout.nativeBodyOffsetX+base.scrollbarBaseX;
    }
    /**
     * Slot.xDisplayPosition 是容器 GUI-local 坐标，绝不能写入 screenX。
     * 新窗口只发生水平扩展，因此槽位 Y 保持原生 GUI-local 值。
     */
    public static int slotDisplayX(int originalSlotX, int bodyOffsetX) {
        return originalSlotX + bodyOffsetX;
    }

    public static int slotDisplayY(int originalSlotY) {
        return originalSlotY;
    }

    public static int guiLocalToScreenX(int guiLeft, int slotDisplayX) {
        return guiLeft + slotDisplayX;
    }

    public static int guiLocalToScreenY(int guiTop, int slotDisplayY) {
        return guiTop + slotDisplayY;
    }
}
