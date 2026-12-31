package dev.gtnh.aecategories.client.layout;

import dev.gtnh.aecategories.core.text.Text;
/**
 * UI-03 R5：布局唯一事实源。
 *
 * 所有 native* 参数必须来自 AE2 原生 GUI/Container 的实际值。
 * 特别注意：viewCellBaseX 是容器槽位的原生 GUI-local X，已包含与主体边缘的间距。
 * 本类只计算附属 UI 的布局，不改变 AE2 的列数、槽位索引、网络或存取逻辑。
 */
public final class TerminalLayout {
    private TerminalLayout() {}
    public enum Mode { WIDE, COLLAPSED, NATIVE_FALLBACK }

    public static final class Rect {
        public final int x, y, width, height;
        public Rect(int x, int y, int width, int height) {
            if (width < 0 || height < 0) throw new IllegalArgumentException(Text.tr("矩形尺寸不能为负数"));
            this.x = x; this.y = y; this.width = width; this.height = height;
        }
        public int right() { return x + width; }
        public int bottom() { return y + height; }
        public boolean contains(int px, int py) {
            return px >= x && px < right() && py >= y && py < bottom();
        }
    }

    public static final class Input {
        public final int screenWidth, screenHeight, nativeGuiLeft, nativeGuiTop;
        public final int navWide, navCollapsed, leftControlWidth;
        public final int nativeBodyWidth, nativeBodyHeight;
        public final int viewCellBaseX, viewCellWidth, viewCellHeight, viewCellTop;
        public final int outerGaps;
        public final boolean hasViewCells;

        public Input(int screenWidth, int screenHeight, int nativeGuiLeft, int nativeGuiTop,
                int navWide, int navCollapsed, int leftControlWidth,
                int nativeBodyWidth, int nativeBodyHeight, int viewCellBaseX,
                int viewCellWidth, int viewCellHeight, int viewCellTop,
                int outerGaps, boolean hasViewCells) {
            positive(screenWidth, "screenWidth");
            positive(screenHeight, "screenHeight");
            // guiLeft/guiTop 允许负数：AE2 原生 GUI 在小屏幕下可能超出屏幕边界。
            positive(navWide, "navWide");
            positive(navCollapsed, "navCollapsed");
            nonnegative(leftControlWidth, "leftControlWidth");
            positive(nativeBodyWidth, "nativeBodyWidth");
            positive(nativeBodyHeight, "nativeBodyHeight");
            nonnegative(viewCellBaseX, "viewCellBaseX");
            positive(viewCellWidth, "viewCellWidth");
            nonnegative(viewCellHeight, "viewCellHeight");
            nonnegative(viewCellTop, "viewCellTop");
            nonnegative(outerGaps, "outerGaps");
            this.screenWidth = screenWidth; this.screenHeight = screenHeight;
            this.nativeGuiLeft = nativeGuiLeft; this.nativeGuiTop = nativeGuiTop;
            this.navWide = navWide; this.navCollapsed = navCollapsed;
            this.leftControlWidth = leftControlWidth;
            this.nativeBodyWidth = nativeBodyWidth; this.nativeBodyHeight = nativeBodyHeight;
            this.viewCellBaseX = viewCellBaseX;
            this.viewCellWidth = hasViewCells ? viewCellWidth : 0;
            this.viewCellHeight = hasViewCells ? viewCellHeight : 0;
            this.viewCellTop = viewCellTop; this.outerGaps = outerGaps;
            this.hasViewCells = hasViewCells;
        }
    }

    public static final class Result {
        public final Mode mode;
        public final int guiLeft, guiTop, totalWidth, totalHeight, nativeBodyOffsetX;
        public final Rect navRect, leftControlRect, nativeBodyRect, viewCellRect;
        private Result(Mode mode, int left, int top, int width, int height, Rect nav,
                Rect controls, Rect body, Rect cells, int bodyOffset) {
            this.mode = mode; guiLeft = left; guiTop = top;
            totalWidth = width; totalHeight = height;
            navRect = nav; leftControlRect = controls; nativeBodyRect = body;
            viewCellRect = cells; nativeBodyOffsetX = bodyOffset;
        }

        /** Move the complete custom shell horizontally without changing its size. */
        public Result shifted(int dx) {
            if (dx == 0) {
                return this;
            }
            return new Result(mode, guiLeft + dx, guiTop, totalWidth, totalHeight,
                    shift(navRect, dx), shift(leftControlRect, dx),
                    shift(nativeBodyRect, dx), shift(viewCellRect, dx),
                    nativeBodyOffsetX);
        }

        private static Rect shift(Rect rect, int dx) {
            return new Rect(rect.x + dx, rect.y, rect.width, rect.height);
        }
    }

    public static Result calculate(Input in) {
        int extraRight = 0;
        if (in.hasViewCells) {
            // viewCellBaseX 是固定的容器局部坐标；只有槽位超出主体右边缘时才扩展总宽度。
            extraRight = Math.max(0, in.viewCellBaseX + in.viewCellWidth - in.nativeBodyWidth);
        }
        int fixed = in.leftControlWidth + in.nativeBodyWidth + extraRight + in.outerGaps;
        int nav = in.navWide;
        Mode mode = nav == in.navCollapsed ? Mode.COLLAPSED : Mode.WIDE;
        if (!fits(in.screenWidth, fixed + nav)) { nav = in.navCollapsed; mode = Mode.COLLAPSED; }

        if (!fits(in.screenWidth, fixed + nav)) {
            // 附属 UI 让位：原生主体必须回到 AE2 自己计算出的 guiLeft/guiTop。
            // 不把 View Cell 的外伸宽度纳入居中锚点，否则会挪动原生终端。
            int left = in.nativeGuiLeft;
            int top = in.nativeGuiTop;
            Rect empty = new Rect(left, top, 0, 0);
            Rect body = new Rect(left, top, in.nativeBodyWidth, in.nativeBodyHeight);
            Rect cells = in.hasViewCells
                    ? new Rect(body.x + in.viewCellBaseX, top + in.viewCellTop,
                        in.viewCellWidth, in.viewCellHeight)
                    : new Rect(body.right(), top, 0, 0);
            return new Result(Mode.NATIVE_FALLBACK, left, top,
                    in.nativeBodyWidth + extraRight, in.nativeBodyHeight,
                    empty, empty, body, cells, 0);
        }

        int total = fixed + nav;
        int left = (in.screenWidth - total) / 2;
        int top = in.nativeGuiTop;
        int x = left;
        Rect navRect = new Rect(x, top, nav, in.nativeBodyHeight); x += nav;
        Rect controls = new Rect(x, top, in.leftControlWidth, in.nativeBodyHeight); x += in.leftControlWidth;
        Rect body = new Rect(x, top, in.nativeBodyWidth, in.nativeBodyHeight);
        Rect cells = in.hasViewCells
                ? new Rect(body.x + in.viewCellBaseX, top + in.viewCellTop,
                    in.viewCellWidth, in.viewCellHeight)
                : new Rect(body.right(), top, 0, 0);
        // 这是新窗口内部的 GUI-local 偏移，不是相对旧原生窗口的屏幕平移量。
        // 虚拟槽位与滚动条都使用该值将原生局部坐标映射到扩展 GUI。
        return new Result(mode, left, top, total, in.nativeBodyHeight,
                navRect, controls, body, cells, body.x - left);
    }

    private static boolean fits(int screen, int width) { return width <= screen; }
    private static void positive(int n, String name) {
        if (n <= 0) throw new IllegalArgumentException(name);
    }
    private static void nonnegative(int n, String name) {
        if (n < 0) throw new IllegalArgumentException(name);
    }
}
