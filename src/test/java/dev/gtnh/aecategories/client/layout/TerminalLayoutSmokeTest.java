package dev.gtnh.aecategories.client.layout;

/** Java 8 smoke tests；不依赖 JUnit/Minecraft。 */
public final class TerminalLayoutSmokeTest {
    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
    private static TerminalLayout.Input in(int sw, int sh, int nativeLeft, int nativeTop,
            int bodyW, int bodyH, boolean cells) {
        return new TerminalLayout.Input(sw, sh, nativeLeft, nativeTop,
                140, 48, 36, bodyW, bodyH,
                206, 18, 90, 8, 16, cells);
    }
    private static void checkCell(TerminalLayout.Result r, String where) {
        check(r.viewCellRect.x == r.nativeBodyRect.x + 206,
                where + ": View Cell X 必须是主体 X + 206");
        check(r.viewCellRect.width == 18 && r.viewCellRect.height == 90,
                where + ": View Cell 应为 18x90");
        check(r.viewCellRect.y == r.guiTop + 8, where + ": View Cell Y 应为 guiTop+8");
    }
    private static void checkMap(TerminalLayout.Result layout, int actualNativeGuiLeft,
            String where) {
        TerminalCoordinateMap.NativeMetrics base = new TerminalCoordinateMap.NativeMetrics(
                actualNativeGuiLeft, layout.guiTop, 9, 18, 206, 8, 175);
        TerminalCoordinateMap.Mapped mapped = TerminalCoordinateMap.map(layout, base);
        check(mapped.viewCellScreenX == layout.viewCellRect.x, where + ": 映射 X 与区域矩形不一致");
        check(mapped.viewCellScreenY == layout.viewCellRect.y, where + ": 映射 Y 与区域矩形不一致");
        check(layout.nativeBodyOffsetX == layout.nativeBodyRect.x - layout.guiLeft,
                where + ": nativeBodyOffsetX 必须是相对新窗口 guiLeft 的局部偏移");
    }
    public static void main(String[] args) {
        // 480px logical width: full 416px shell fits; smaller widths degrade progressively.
        TerminalLayout.Result normal = TerminalLayout.calculate(in(480, 270, 142, 37, 195, 204, true));
        check(normal.mode == TerminalLayout.Mode.WIDE, "Scale4 普通布局应为 WIDE");
        check(normal.totalWidth == 416, "普通布局总宽应为 416");
        checkCell(normal, "normal 195");
        checkMap(normal, 142, "normal 195");
        check(normal.guiLeft == 32, "Scale4 扩展窗口左边界应为 32");
        check(normal.nativeBodyRect.x == 208, "Scale4 原生主体应从 x=208 开始");
        check(normal.nativeBodyOffsetX == 176, "Scale4 nativeBodyOffsetX 应为 176");

        // Scale 3 commonly yields a wider logical canvas than Scale 4. NEI
        // side panels are not part of TerminalLayout's available-width math.
        TerminalLayout.Result scale3 = TerminalLayout.calculate(
                in(640, 360, 222, 78, 195, 204, true));
        check(scale3.mode == TerminalLayout.Mode.WIDE,
                "640px logical width (typical Scale 3) should keep full navigation");
        check(scale3.navRect.width == 140, "Scale 3 should retain full 140px navigation");
        TerminalCoordinateMap.NativeMetrics normalMetrics =
                new TerminalCoordinateMap.NativeMetrics(142, 37, 9, 18, 206, 8, 175);
        check(TerminalCoordinateMap.scrollbarInExpandedGui(normal, normalMetrics) == 351,
                "滚动条 GUI-local X 应为 351");
        int virtualSlotLocalX = TerminalCoordinateMap.slotDisplayX(9, normal.nativeBodyOffsetX);
        int virtualSlotLocalY = TerminalCoordinateMap.slotDisplayY(18);
        check(virtualSlotLocalX == 185, "虚拟槽 x=9 的 GUI-local 坐标应为 185");
        check(virtualSlotLocalY == 18, "虚拟槽 Y 应保持原生 GUI-local 坐标 18");
        check(TerminalCoordinateMap.guiLocalToScreenX(normal.guiLeft, virtualSlotLocalX) == 217,
                "虚拟槽屏幕 X 应为 guiLeft + slotDisplayX");
        check(TerminalCoordinateMap.guiLocalToScreenY(normal.guiTop, virtualSlotLocalY) == 55,
                "虚拟槽屏幕 Y 应为 guiTop + slotDisplayY");

        // View Cell：槽位局部坐标与屏幕映射必须闭环一致。
        int cellSlotLocalX = TerminalCoordinateMap.slotDisplayX(206, normal.nativeBodyOffsetX);
        int cellSlotLocalY = TerminalCoordinateMap.slotDisplayY(8);
        check(cellSlotLocalX == 382, "View Cell GUI-local X 应为 382");
        check(TerminalCoordinateMap.guiLocalToScreenX(normal.guiLeft, cellSlotLocalX)
                == normal.viewCellRect.x, "View Cell local->screen X 与布局矩形不一致");
        check(TerminalCoordinateMap.guiLocalToScreenY(normal.guiTop, cellSlotLocalY)
                == normal.viewCellRect.y, "View Cell local->screen Y 与布局矩形不一致");

        // 主体宽度 258：View Cell 的 X 仍是 body.x+206，而不是 body.right+gap。
        TerminalLayout.Result tall = TerminalLayout.calculate(in(1280, 720, 511, 91, 258, 258, true));
        check(tall.totalHeight == 258 && tall.nativeBodyRect.height == 258, "nativeBodyHeight 未生效");
        check(tall.guiTop == 91, "必须保留原生 guiTop");
        checkCell(tall, "tall 258");
        checkMap(tall, 511, "tall 258");

        // The only narrow state is the third design: a 48px collapsed rail.
        // There is no intermediate 104px COMPACT state.
        TerminalLayout.Result collapsed = TerminalLayout.calculate(in(390, 270, 97, 33, 195, 204, true));
        check(collapsed.mode == TerminalLayout.Mode.COLLAPSED, "390px 应直接进入 COLLAPSED");
        check(collapsed.navRect.width == 48, "COLLAPSED 导航栏宽度应为 48");
        check(collapsed.nativeBodyOffsetX == 84, "COLLAPSED 主体局部偏移应为 84");

        TerminalLayout.Result narrowerCollapsed = TerminalLayout.calculate(in(350, 270, 77, 33, 195, 204, true));
        check(narrowerCollapsed.mode == TerminalLayout.Mode.COLLAPSED, "350px 仍应进入 COLLAPSED");
        check(narrowerCollapsed.navRect.width == 48, "350px 下 COLLAPSED 宽度应为 48");

        TerminalLayout.Input forcedInput = new TerminalLayout.Input(
                640, 360, 222, 78, 48, 48, 36, 195, 204,
                206, 18, 90, 8, 16, true);
        TerminalLayout.Result forcedCollapsed = TerminalLayout.calculate(forcedInput);
        check(forcedCollapsed.mode == TerminalLayout.Mode.COLLAPSED,
                "手动收窄必须直接使用 COLLAPSED 状态");
        check(forcedCollapsed.navRect.width == 48,
                "手动收窄不能经过中间宽度");

        TerminalLayout.Result tooNarrow = TerminalLayout.calculate(in(300, 270, 52, 33, 195, 204, true));
        check(tooNarrow.mode == TerminalLayout.Mode.NATIVE_FALLBACK,
                "300px 不足以容纳最小附属 UI，应回退原生");
        check(tooNarrow.nativeBodyRect.x == 52, "窄屏回退必须保留原生主体锚点");

        // FULL：空间不足时回退，主体仍使用 AE2 实测 guiLeft/guiTop。
        TerminalLayout.Result full = TerminalLayout.calculate(in(960, 540, 4, 73, 951, 204, true));
        check(full.mode == TerminalLayout.Mode.NATIVE_FALLBACK, "FULL 超宽应回退原生");
        check(full.nativeBodyRect.x == 4, "FULL 回退不得改变原生 guiLeft");
        checkCell(full, "FULL 951");
        checkMap(full, 4, "FULL 951");

        // 核心回退回归：View Cell 外伸 29px，但不得把原生 195px 主体左移 14px。
        TerminalLayout.Result fallback = TerminalLayout.calculate(in(280, 270, 42, 29, 195, 204, true));
        check(fallback.mode == TerminalLayout.Mode.NATIVE_FALLBACK, "280px 应回退原生");
        check(fallback.nativeBodyRect.x == 42, "回退主体必须使用原生 guiLeft=42");
        check(fallback.nativeBodyOffsetX == 0, "原生回退时主体局部偏移应为 0");
        check(fallback.viewCellRect.x == 42 + 206, "回退 View Cell 必须锚定原生主体");
        checkCell(fallback, "NATIVE_FALLBACK 195");
        checkMap(fallback, 42, "NATIVE_FALLBACK 195");

        // 负 guiTop：保留 AE2 原生结果，不得抛异常或擅自钳制到 0。
        TerminalLayout.Result negativeTop = TerminalLayout.calculate(in(280, 120, 42, -42, 195, 204, true));
        check(negativeTop.mode == TerminalLayout.Mode.NATIVE_FALLBACK, "小屏应回退");
        check(negativeTop.guiTop == -42, "负 guiTop 必须原样保留");
        checkCell(negativeTop, "negative guiTop");

        // 无 View Cell：不预留外伸宽度，矩形为空。
        TerminalLayout.Result noCells = TerminalLayout.calculate(in(1280, 720, 542, 55, 195, 204, false));
        check(noCells.viewCellRect.width == 0 && noCells.viewCellRect.height == 0,
                "无 View Cell 不应占位");

        // 滚动条仍以原生基准坐标为输入，扩展布局仅加主体偏移。
        TerminalCoordinateMap.NativeMetrics metrics = new TerminalCoordinateMap.NativeMetrics(
                142, 100, 9, 18, 206, 8, 175);
        check(TerminalCoordinateMap.scrollbarInExpandedGui(normal, metrics) == 351,
                "滚动条 GUI-local X 应为 351");

        // Navigation hit testing follows the actual Result rect, including
        // explicit right-shift and responsive collapse.
        TerminalLayout.Result shifted = normal.shifted(37);
        check(shifted.guiLeft == normal.guiLeft + 37, "shifted guiLeft");
        check(shifted.navRect.x == normal.navRect.x + 37, "shifted navRect x");
        check(shifted.nativeBodyRect.x == normal.nativeBodyRect.x + 37,
                "shifted body x");
        check(shifted.navRect.contains(shifted.navRect.x + 1, shifted.navRect.y + 1),
                "shifted nav hit");
        check(!shifted.navRect.contains(normal.navRect.x + 1, normal.navRect.y + 1),
                "old nav coordinate must not hit after shift");
        check(!shifted.navRect.contains(shifted.navRect.right(), shifted.navRect.y + 1),
                "nav right edge is exclusive");
        check(collapsed.navRect.contains(collapsed.navRect.x + 1, collapsed.navRect.y + 1),
                "collapsed nav hit");

        System.out.println("TerminalLayoutSmokeTest: ALL CHECKS PASSED");
        System.out.println("Fallback anchor: native guiLeft/guiTop preserved, including negative guiTop");
        System.out.println("Coordinate map: normal / collapsed / tall / FULL / fallback aligned");
        System.out.println("Responsive modes: WIDE / COLLAPSED / NATIVE_FALLBACK");
        System.out.println("Scale4 layout: " + normal.mode + ", totalWidth=" + normal.totalWidth);
    }
}
