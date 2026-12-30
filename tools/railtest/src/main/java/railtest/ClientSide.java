package railtest;

import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.*;
import java.util.*;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.*;
import net.minecraft.client.shader.Framebuffer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;
import train.client.render.*;
import train.common.api.*;

/** The client half of Sheet. */
class ClientSide {
    static final int W = 960, H = 320; static final float ACROSS = 24, UP = 8;   // 40 pixels per block
    static Framebuffer fb;
    static final Set<String> seen = new HashSet<>();

    static void draw(Sheet s) {
        List<Integer> ids = new ArrayList<>(); for (EntityRollingStock c : s.now) ids.add(c.getEntityId());
        List<Integer> dirs = new ArrayList<>(s.dirs);
        Minecraft mc = Minecraft.getMinecraft();
        mc.addScheduledTask(() -> {
            try {
                for (int i = 0; i < ids.size(); i++) {
                    Entity e = mc.world.getEntityByID(ids.get(i));
                    if (!(e instanceof EntityRollingStock)) { s.out.println("NOTSEEN\t" + s.now.get(i).getClass().getSimpleName() + "\t" + dirs.get(i)); continue; }
                    one(s, (EntityRollingStock) e, dirs.get(i));
                }
            } catch (Throwable t) { t.printStackTrace(); s.out.println("CRASH\t" + t); }
            s.drawn = true;
        });
    }

    static void one(Sheet s, EntityRollingStock e, int d) throws Exception {
        String n = e.getClass().getSimpleName();
        double fx = RailTest.DX[d], fz = RailTest.DZ[d];
        double bogie = e.bogieLoco == null ? 0 : (e.bogieLoco.posX - e.posX) * fx + (e.bogieLoco.posZ - e.posZ) * fz;
        List<Integer> cols = new ArrayList<>(); int was = e.getColor();
        if (d == 0 && e.acceptedColors != null) for (Object c : e.acceptedColors) cols.add(((Number) c).intValue());
        if (cols.isEmpty()) cols.add(was);
        Set<Integer> pictures = new HashSet<>(); int first = cols.get(0);
        for (int c : cols) {
            if (d == 0) e.setColor(c);
            Object[] side = shot(e, d, false), end = shot(e, d, true);
            pictures.add(Arrays.hashCode((int[]) side[5]));
            if (d == 0) save((int[]) side[5], new File(s.dir, (c == first ? "stock/" : "livery/") + n + "_" + AbstractTrains.getColorAsString(c) + ".png"));
            StringBuilder b = new StringBuilder("ROW\t" + n + "\t" + d + "\t" + c + "\t" + (e.bogieLoco != null) + String.format("\t%.2f", bogie));
            for (int i = 0; i < 5; i++) b.append("\t").append(side[i]); for (int i = 0; i < 5; i++) b.append("\t").append(end[i]);
            if (c == first && e.canBeRidden()) {   // where the rider ends up, by the same yaw the model was just drawn with
                EntityArmorStand r = new EntityArmorStand(e.world, e.posX, e.posY, e.posZ);
                Entity old = e.riddenByEntity; r.startRiding(e, true); e.riddenByEntity = r; e.updatePassenger(r);
                double x = r.posX - e.posX, z = r.posZ - e.posZ; int side1 = (d + 1) & 3;
                b.append(String.format("\t%.2f\t%.2f\t%.2f", x * fx + z * fz, x * RailTest.DX[side1] + z * RailTest.DZ[side1], r.posY - e.posY)); r.dismountRidingEntity(); e.riddenByEntity = old;
            }
            s.out.println(b);
        }
        if (d == 0) { e.setColor(was); if (pictures.size() < cols.size()) s.out.println("SAMELIVERY\t" + n + "\t" + pictures.size() + " pictures for " + cols); }
    }

    /** {min, max along, min, max up, magenta share, pixels}; everything in blocks from the entity's own position */
    static Object[] shot(EntityRollingStock e, int d, boolean end) {
        Minecraft mc = Minecraft.getMinecraft();
        if (fb == null) fb = new Framebuffer(W, H, true);
        mc.getTextureManager().bindTexture(net.minecraft.client.renderer.texture.TextureMap.LOCATION_BLOCKS_TEXTURE);   // so that a train that binds nothing shows it
        fb.setFramebufferColor(0.62f, 0.70f, 0.76f, 1); fb.framebufferClear(); fb.bindFramebuffer(true);
        GlStateManager.matrixMode(GL11.GL_PROJECTION); GlStateManager.pushMatrix(); GlStateManager.loadIdentity();
        GlStateManager.ortho(-ACROSS / 2, ACROSS / 2, -2, UP - 2, -60, 60);
        GlStateManager.matrixMode(GL11.GL_MODELVIEW); GlStateManager.pushMatrix(); GlStateManager.loadIdentity();
        GlStateManager.enableDepth(); GlStateManager.depthMask(true); GlStateManager.enableTexture2D(); GlStateManager.disableFog(); GlStateManager.enableAlpha(); GlStateManager.enableRescaleNormal(); GlStateManager.color(1, 1, 1, 1);
        GlStateManager.rotate((float) Math.toDegrees(Math.atan2(RailTest.DZ[d], RailTest.DX[d])) + (end ? 90 : 0), 0, 1, 0);
        RenderHelper.enableStandardItemLighting(); GlStateManager.enableCull(); GlStateManager.disableBlend(); mc.entityRenderer.enableLightmap();
        RenderRollingStock.renderTheMinecart(e, 0, 0, 0, e.rotationYaw, 1);
        mc.entityRenderer.disableLightmap(); RenderHelper.disableStandardItemLighting();
        FloatBuffer z = BufferUtils.createFloatBuffer(W * H); GL11.glReadPixels(0, 0, W, H, GL11.GL_DEPTH_COMPONENT, GL11.GL_FLOAT, z);
        IntBuffer c = BufferUtils.createIntBuffer(W * H); GL11.glReadPixels(0, 0, W, H, org.lwjgl.opengl.GL12.GL_BGRA, org.lwjgl.opengl.GL12.GL_UNSIGNED_INT_8_8_8_8_REV, c);
        GlStateManager.matrixMode(GL11.GL_PROJECTION); GlStateManager.popMatrix(); GlStateManager.matrixMode(GL11.GL_MODELVIEW); GlStateManager.popMatrix();
        mc.getFramebuffer().bindFramebuffer(true);
        int x0 = W, x1 = -1, y0 = H, y1 = -1, n = 0, mag = 0; int[] px = new int[W * H];
        for (int y = 0; y < H; y++) for (int x = 0; x < W; x++) {
            int i = y * W + x, q = c.get(i); px[(H - 1 - y) * W + x] = q;
            if (z.get(i) >= 0.99999f) continue;
            n++; x0 = Math.min(x0, x); x1 = Math.max(x1, x); y0 = Math.min(y0, y); y1 = Math.max(y1, y);
            int r = q >> 16 & 255, g = q >> 8 & 255, b = q & 255; if (r > 60 && g < r / 8 && Math.abs(r - b) < 12) mag++;
        }
        float k = W / ACROSS;
        return new Object[]{f(x0 / k - ACROSS / 2), f((x1 + 1) / k - ACROSS / 2), f(y0 / k - 2), f((y1 + 1) / k - 2), n == 0 ? "EMPTY" : f(mag / (float) n), px};
    }
    static String f(float v) { return String.format("%.2f", v); }

    static void save(int[] px, File f) throws Exception {
        f.getParentFile().mkdirs(); BufferedImage b = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB); b.setRGB(0, 0, W, H, px, 0, W); javax.imageio.ImageIO.write(b, "png", f);
    }

    static void menu(Sheet s, String what, boolean server, boolean riding) {
        Minecraft mc = Minecraft.getMinecraft();
        mc.addScheduledTask(() -> {
            GuiScreen g = mc.currentScreen; String k = g == null ? "none" : g.getClass().getSimpleName();
            s.out.println("MENU\t" + what + "\t" + k + "\tserver=" + server + "\triding=" + riding);
            if (g != null && seen.add(k)) {
                try {
                    int w = mc.displayWidth, h = mc.displayHeight; mc.getFramebuffer().bindFramebuffer(true);
                    IntBuffer c = BufferUtils.createIntBuffer(w * h); GL11.glReadPixels(0, 0, w, h, org.lwjgl.opengl.GL12.GL_BGRA, org.lwjgl.opengl.GL12.GL_UNSIGNED_INT_8_8_8_8_REV, c);
                    BufferedImage b = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB); for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) b.setRGB(x, h - 1 - y, c.get(y * w + x));
                    new File(s.dir, "menus").mkdirs(); javax.imageio.ImageIO.write(b, "png", new File(s.dir, "menus/" + k + ".png"));
                } catch (Exception x) { x.printStackTrace(); }
            }
        });
    }
    static void close() { Minecraft mc = Minecraft.getMinecraft(); mc.addScheduledTask(() -> { if (mc.currentScreen != null) mc.player.closeScreen(); }); }

    /** textures that were asked for and do not exist */
    @SuppressWarnings("unchecked")
    static void end(Sheet s) {
        Minecraft mc = Minecraft.getMinecraft();
        mc.addScheduledTask(() -> {
            Map<ResourceLocation, ITextureObject> m = net.minecraftforge.fml.relauncher.ReflectionHelper.getPrivateValue(TextureManager.class, mc.getTextureManager(), "mapTextureObjects", "field_110585_a");
            for (Map.Entry<ResourceLocation, ITextureObject> t : m.entrySet()) if (t.getValue() == TextureUtil.MISSING_TEXTURE) s.out.println("NOTEXTURE\t" + t.getKey());
            s.out.println("DONE");
        });
    }
}
