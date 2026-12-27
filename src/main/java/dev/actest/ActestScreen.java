package dev.actest;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import java.util.function.IntSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

public class ActestScreen extends Screen {
    private static final int BG = 0xFF0C111D;
    private static final int BORDER = 0xFF1F2B45;
    private static final int HEADER = 0xFF111828;
    private static final int BTN = 0xFF141B2E;
    private static final int BTN_BORDER = 0xFF26334F;
    private static final int TEXT = 0xFFE6EAF2;
    private static final int MUTED = 0xFF8A94AB;
    private static final int DIM = 0xFF566079;
    private static final int ACCENT = 0xFF3CC8F0;
    private static final int OK = 0xFF55FF55;
    private static final int BAD = 0xFFFF5555;
    private static final int PW = 420;
    private static final int PH = 372;
    private final List<Toggle> toggles = new ArrayList<>();
    private final List<Slider> sliders = new ArrayList<>();
    private int px;
    private int py;
    private long lastFrame = System.nanoTime();

    public ActestScreen() {
        super(Component.literal("AC Test"));
    }

    @Override
    protected void init() {
        this.px = (this.width - PW) / 2;
        this.py = Math.max(2, (this.height - PH) / 2);
        this.toggles.clear();
        this.sliders.clear();
        this.toggles.add(new Toggle("Auto-Hit", () -> Modules.autoHit, () -> Modules.autoHit = !Modules.autoHit));
        this.toggles.add(new Toggle("B-Hop", () -> Modules.bhop, () -> Modules.bhop = !Modules.bhop));
        this.toggles.add(new Toggle("Auto-Totem", () -> Modules.autoTotem, () -> Modules.autoTotem = !Modules.autoTotem));
        this.toggles.add(new Toggle("Auto-Sprint", () -> Modules.autoSprint, () -> Modules.autoSprint = !Modules.autoSprint));
        this.toggles.add(new Toggle("Ziel: Spieler", () -> Modules.targetPlayers, () -> Modules.targetPlayers = !Modules.targetPlayers));
        this.toggles.add(new Toggle("Ziel: Mobs", () -> Modules.targetMobs, () -> Modules.targetMobs = !Modules.targetMobs));
        this.toggles.add(new Toggle("Auto-Target", () -> Modules.autoTarget, () -> Modules.autoTarget = !Modules.autoTarget));
        this.toggles.add(new Toggle("Fly", () -> Modules.fly, () -> Modules.fly = !Modules.fly));
        this.toggles.add(new Toggle("Scaffold", () -> Modules.scaffold, () -> Modules.scaffold = !Modules.scaffold));
        this.toggles.add(new Toggle("Auto-Crit", () -> Modules.autoCrit, () -> Modules.autoCrit = !Modules.autoCrit));
        this.toggles.add(new Toggle("Reach", () -> Modules.reach, () -> Modules.reach = !Modules.reach));
        this.toggles.add(new Toggle("Trigger-Bot", () -> Modules.trigger, () -> Modules.trigger = !Modules.trigger));
        this.toggles.add(new Toggle("Shield-Break", () -> Modules.trigShield, () -> Modules.trigShield = !Modules.trigShield));
        this.toggles.add(new Toggle("Web", () -> Modules.trigWeb, () -> Modules.trigWeb = !Modules.trigWeb));
        this.toggles.add(new Toggle("Lava", () -> Modules.trigLava, () -> Modules.trigLava = !Modules.trigLava));
        this.toggles.add(new Toggle("Drain", () -> Modules.trigDrain, () -> Modules.trigDrain = !Modules.trigDrain));
        this.toggles.add(new Toggle("Unsterblich", GodMode::isEnabled, GodMode::flip));
        int gap = 6;
        int gw = (380 - gap) / 2;
        int gw3 = (380 - 2 * gap) / 3;

        for (int i = 0; i < this.toggles.size(); i++) {
            Toggle t = this.toggles.get(i);
            t.x = this.px + 20 + i % 3 * (gw3 + gap);
            t.y = this.py + 62 + i / 3 * 24;
            t.w = gw3;
            t.h = 22;
        }

        ActestConfig cfg = ActestConfig.get();
        List<Slider> list = new ArrayList<>();
        list.add(
            new Slider(
                10, 80, () -> cfg.hitRangeTenths, v -> cfg.hitRangeTenths = v, v -> String.format(Locale.ROOT, "Abstand: %.1f Blöcke", v / 10.0)
            )
        );
        list.add(
            new Slider(
                1, 20, () -> cfg.hitInterval, v -> cfg.hitInterval = v, v -> String.format(Locale.ROOT, "Intervall: %d Ticks", v)
            )
        );
        list.add(new Slider(1, 10, () -> cfg.maxTargets, v -> cfg.maxTargets = v, v -> "Max. Ziele: " + v));
        list.add(
            new Slider(
                10, 40, () -> cfg.bhopSpeedTenths, v -> cfg.bhopSpeedTenths = v, v -> String.format(Locale.ROOT, "B-Hop Tempo: x%.1f", v / 10.0)
            )
        );
        list.add(
            new Slider(
                5, 50, () -> cfg.flySpeedTenths, v -> cfg.flySpeedTenths = v, v -> String.format(Locale.ROOT, "Fly Tempo: x%.1f", v / 10.0)
            )
        );
        list.add(
            new Slider(
                30, 60, () -> cfg.reachTenths, v -> cfg.reachTenths = v, v -> "Reach: " + String.format(Locale.ROOT, "%.1f", v / 10.0)
            )
        );
        list.add(new Slider(1, 4, () -> cfg.scaffoldPerTick, v -> cfg.scaffoldPerTick = v, v -> "Scaffold: " + v + " Bl./Tick"));
        list.add(new Slider(0, 3, () -> cfg.scaffoldAhead, v -> cfg.scaffoldAhead = v, v -> "Scaffold voraus: " + v));

        for (int i = 0; i < list.size(); i++) {
            Slider sl = list.get(i);
            sl.x = this.px + 20 + i % 2 * (gw + gap);
            sl.y = this.py + 212 + i / 2 * 34;
            sl.w = gw;
            this.sliders.add(sl);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor gfx, int mouseX, int mouseY, float delta) {
        super.extractRenderState(gfx, mouseX, mouseY, delta);
        long now = System.nanoTime();
        float dt = Math.min(0.1F, (float)(now - this.lastFrame) / 1.0E9F);
        this.lastFrame = now;
        Minecraft mc = Minecraft.getInstance();
        boolean allowed = Guard.allowed(mc);
        int x1 = this.px;
        int y1 = this.py;
        int x2 = this.px + PW;
        int y2 = this.py + PH;
        gfx.fill(x1 - 1, y1 - 1, x2 + 1, y2 + 1, 0x73000000);
        gfx.fill(x1, y1, x2, y2, BORDER);
        gfx.fill(x1 + 1, y1 + 1, x2 - 1, y2 - 1, BG);
        gfx.fill(x1 + 1, y1 + 1, x2 - 1, y1 + 28, HEADER);
        gfx.fill(x1 + 1, y1 + 28, x2 - 1, y1 + 29, ACCENT);
        int tx = x1 + 14;
        int ty = y1 + 10;
        Component t1 = Component.literal("AC Test").withStyle(st -> st.withBold(true));
        gfx.text(this.font, t1, tx, ty, TEXT);
        tx += this.font.width(t1);
        Component t2 = Component.literal(" » ").withStyle(st -> st.withBold(true));
        gfx.text(this.font, t2, tx, ty, ACCENT);
        tx += this.font.width(t2);
        gfx.text(this.font, Component.literal("/pvp"), tx, ty, MUTED);
        String status;
        int statusColor;
        switch (Guard.state(mc)) {
            case ALLOWED:
                status = "Server: " + Guard.serverName(mc) + "  ·  freigegeben";
                statusColor = OK;
                break;
            case SINGLEPLAYER:
                status = "Einzelspieler  ·  freigegeben";
                statusColor = OK;
                break;
            default:
                status = "Server: " + Guard.serverName(mc) + "  ·  gesperrt (nicht in actest.json)";
                statusColor = BAD;
        }

        gfx.text(this.font, Component.literal(status), this.px + 20, this.py + 40, statusColor);

        for (Toggle t : this.toggles) {
            boolean hovered = t.contains(mouseX, mouseY);
            t.hover = t.hover + ((hovered ? 1.0F : 0.0F) - t.hover) * (1.0F - (float)Math.exp(-dt * 14.0F));
            boolean on = t.get.getAsBoolean();
            int accent = on ? OK : ACCENT;
            int border = lerp(BTN_BORDER, accent, t.hover);
            int bg = lerp(BTN, mix(accent, 0.22F), t.hover * 0.9F);
            gfx.fill(t.x, t.y, t.x + t.w, t.y + t.h, border);
            gfx.fill(t.x + 1, t.y + 1, t.x + t.w - 1, t.y + t.h - 1, bg);
            int midY = t.y + (t.h - 9) / 2 + 1;
            gfx.text(this.font, Component.literal(t.label), t.x + 8, midY, allowed ? TEXT : DIM);
            Component val = Component.literal(on ? "An" : "Aus");
            gfx.text(this.font, val, t.x + t.w - 8 - this.font.width(val), midY, on ? OK : DIM);
        }

        for (Slider s : this.sliders) {
            int v = s.get.getAsInt();
            gfx.text(this.font, Component.literal(s.text.apply(v)), s.x, s.y, allowed ? TEXT : DIM);
            int ty2 = s.y + 17;
            float frac = (float)(v - s.min) / (s.max - s.min);
            int kx = s.x + Math.round(frac * s.w);
            gfx.fill(s.x, ty2, s.x + s.w, ty2 + 4, BTN_BORDER);
            gfx.fill(s.x, ty2, kx, ty2 + 4, ACCENT);
            gfx.fill(kx - 3, ty2 - 4, kx + 3, ty2 + 8, !s.dragging && !s.contains(mouseX, mouseY) ? TEXT : -1);
        }

        Component hint = Component.literal("Alles startet ausgeschaltet. Freigabe: config/actest.json");
        gfx.text(this.font, hint, this.width / 2 - this.font.width(hint) / 2, this.py + PH - 14, DIM);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) {
            return true;
        }

        if (event.button() != 1) {
            return false;
        }

        for (Slider s : this.sliders) {
            if (s.contains(event.x(), event.y())) {
                s.dragging = true;
                s.set.accept(s.valueAt(event.x()));
                return true;
            }
        }

        for (Toggle t : this.toggles) {
            if (t.contains(event.x(), event.y())) {
                Minecraft mc = Minecraft.getInstance();
                if (Guard.allowed(mc)) {
                    t.flip.run();
                    Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                }

                return true;
            }
        }

        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        for (Slider s : this.sliders) {
            if (s.dragging) {
                s.set.accept(s.valueAt(event.x()));
                return true;
            }
        }

        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        boolean was = false;

        for (Slider s : this.sliders) {
            if (s.dragging) {
                s.dragging = false;
                was = true;
            }
        }

        if (was) {
            ActestConfig.save();
            return true;
        } else {
            return super.mouseReleased(event);
        }
    }

    private static int lerp(int c1, int c2, float t) {
        t = Math.max(0.0F, Math.min(1.0F, t));
        int r = Math.round((c1 >> 16 & 0xFF) + ((c2 >> 16 & 0xFF) - (c1 >> 16 & 0xFF)) * t);
        int g = Math.round((c1 >> 8 & 0xFF) + ((c2 >> 8 & 0xFF) - (c1 >> 8 & 0xFF)) * t);
        int b = Math.round((c1 & 0xFF) + ((c2 & 0xFF) - (c1 & 0xFF)) * t);
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    private static int mix(int argb, float keep) {
        int r = Math.round((argb >> 16 & 0xFF) * keep);
        int g = Math.round((argb >> 8 & 0xFF) * keep);
        int b = Math.round((argb & 0xFF) * keep);
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    private static final class Slider {
        final int min;
        final int max;
        final IntSupplier get;
        final IntConsumer set;
        final IntFunction<String> text;
        int x;
        int y;
        int w;
        int h = 28;
        boolean dragging = false;

        Slider(int min, int max, IntSupplier get, IntConsumer set, IntFunction<String> text) {
            this.min = min;
            this.max = max;
            this.get = get;
            this.set = set;
            this.text = text;
        }

        boolean contains(double mx, double my) {
            return mx >= this.x && mx < this.x + this.w && my >= this.y && my < this.y + this.h;
        }

        int valueAt(double mx) {
            double frac = Math.max(0.0, Math.min(1.0, (mx - this.x) / this.w));
            return (int)Math.round(this.min + frac * (this.max - this.min));
        }
    }

    private static final class Toggle {
        final String label;
        final BooleanSupplier get;
        final Runnable flip;
        int x;
        int y;
        int w;
        int h;
        float hover = 0.0F;

        Toggle(String label, BooleanSupplier get, Runnable flip) {
            this.label = label;
            this.get = get;
            this.flip = flip;
        }

        boolean contains(double mx, double my) {
            return mx >= this.x && mx < this.x + this.w && my >= this.y && my < this.y + this.h;
        }
    }
}
