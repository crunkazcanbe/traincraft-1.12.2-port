package railtest;

import java.io.PrintStream;
import java.util.*;

import com.mojang.authlib.GameProfile;
import net.minecraft.block.Block;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.*;
import net.minecraft.inventory.*;
import net.minecraft.item.*;
import net.minecraft.item.crafting.*;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.*;
import net.minecraft.util.math.*;
import net.minecraft.world.*;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.energy.*;
import net.minecraftforge.fluids.*;
import net.minecraftforge.fluids.capability.*;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.oredict.OreDictionary;
import train.common.Traincraft;
import train.common.api.*;
import train.common.api.crafting.ITierRecipe;
import train.common.core.managers.*;
import train.common.entity.rollingStock.*;
import train.common.inventory.TrainCraftingManager;
import train.common.library.*;
import train.common.recipes.*;
import train.common.tile.*;

/** Recipes, machines, menus, fuel and tank slots, energy and fluids. Server side. */
class Things {
    final WorldServer w; final FakePlayer p; final PrintStream out;
    int bad;
    Things(WorldServer w, FakePlayer p, PrintStream out) { this.w = w; this.p = p; this.out = out; }
    void bad(String m) { bad++; out.println("BAD  " + m); }
    void part(String what, int n) { out.println((bad == 0 ? "ok   " : "BAD  ") + what + ": " + n + " checked, " + bad + " bad"); bad = 0; }

    void all() {
        try { recipes(); } catch (Throwable t) { t.printStackTrace(); bad("recipes " + t); }
        try { tables(); } catch (Throwable t) { t.printStackTrace(); bad("tables " + t); }
        try { machines(); } catch (Throwable t) { t.printStackTrace(); bad("machines " + t); }
        try { blocks(); } catch (Throwable t) { t.printStackTrace(); bad("blocks " + t); }
        try { power(); } catch (Throwable t) { t.printStackTrace(); bad("power " + t); }
    }

    void recipes() {
        int n = 0;
        for (IRecipe r : ForgeRegistries.RECIPES) {
            String ns = r.getRegistryName().getNamespace();
            if (!ns.equals("tc") && !ns.equals("traincraft")) continue;
            n++;
            InventoryCrafting inv = new InventoryCrafting(new Container() { public boolean canInteractWith(EntityPlayer q) { return true; } }, 3, 3);
            NonNullList<Ingredient> in = r.getIngredients(); int width = r instanceof net.minecraftforge.common.crafting.IShapedRecipe ? ((net.minecraftforge.common.crafting.IShapedRecipe) r).getRecipeWidth() : 3;
            boolean ok = true;
            for (int i = 0; i < in.size(); i++) {
                if (in.get(i) == Ingredient.EMPTY) continue;
                ItemStack[] s = in.get(i).getMatchingStacks();
                if (s.length == 0) { bad("recipe " + r.getRegistryName() + " -> " + r.getRecipeOutput() + ": part " + i + " does not exist"); ok = false; break; }
                ItemStack one = s[0].copy(); one.setCount(1); if (one.getMetadata() == OreDictionary.WILDCARD_VALUE) one.setItemDamage(0);
                inv.setInventorySlotContents(i % width + i / width * 3, one);
            }
            if (!ok) continue;
            if (r.getRecipeOutput().isEmpty()) { bad("recipe " + r.getRegistryName() + " makes nothing"); continue; }
            if (!r.matches(inv, w)) { bad("recipe " + r.getRegistryName() + " does not match its own parts"); continue; }
            ItemStack got = CraftingManager.findMatchingResult(inv, w);
            if (!ItemStack.areItemsEqual(got, r.getRecipeOutput())) bad("recipe " + r.getRegistryName() + " wants " + r.getRecipeOutput() + " but the grid makes " + got);
        }
        part("crafting recipes", n);
        n = 0;
        for (Map.Entry<ItemStack, ItemStack> e : FurnaceRecipes.instance().getSmeltingList().entrySet()) if (tc(e.getKey()) || tc(e.getValue())) { n++; if (e.getValue().isEmpty()) bad("smelting " + e.getKey()); }
        part("furnace recipes", n);
    }
    static boolean tc(ItemStack s) { return !s.isEmpty() && s.getItem().getRegistryName().getNamespace().equals("tc"); }

    BlockPos spot = new BlockPos(9000, 5, 9000);
    <T extends TileEntity> T place(BlockIDs b, Class<T> c) {
        w.getChunk(spot); w.setBlockToAir(spot); w.setBlockState(spot, b.block.getDefaultState(), 3);
        TileEntity te = w.getTileEntity(spot);
        if (!c.isInstance(te)) throw new RuntimeException(b + " has no " + c.getSimpleName() + " but " + te);
        return c.cast(te);
    }

    void tables() {
        BlockIDs[] ids = {BlockIDs.assemblyTableI, BlockIDs.assemblyTableII, BlockIDs.assemblyTableIII};
        int[] gui = {GuiIDs.CRAFTER_TIER_I, GuiIDs.CRAFTER_TIER_II, GuiIDs.CRAFTER_TIER_III};
        Set<Item> made = new HashSet<>();
        for (IRecipe r : ForgeRegistries.RECIPES) made.add(r.getRecipeOutput().getItem());
        int n = 0;
        for (int tier = 1; tier <= 3; tier++) {
            TileEntity te = place(ids[tier - 1], TileEntity.class); IInventory inv = (IInventory) te;
            Set<Item> crafted = new HashSet<>();
            for (Object o : TierRecipeManager.getInstance().getTierRecipeList(tier)) {
                ITierRecipe r = (ITierRecipe) o; n++;
                ItemStack want = r.getOutput();
                if (want == null || want.isEmpty()) { bad("tier " + tier + " recipe makes nothing: " + r.getInput()); continue; }
                made.add(want.getItem());
                boolean hole = false;
                for (int i = 0; i < 10; i++) {
                    ItemStack s = r.getInput().get(i);
                    if (s != null && s.isEmpty()) hole = true;
                    if (s != null) { s = s.copy(); if (s.getMetadata() == OreDictionary.WILDCARD_VALUE) s.setItemDamage(0); }
                    inv.setInventorySlotContents(i, s == null ? ItemStack.EMPTY : s);
                }
                if (hole) { bad("tier " + tier + " " + want + ": a part does not exist " + r.getInput()); continue; }
                ItemStack[] in = new ItemStack[10]; for (int i = 0; i < 10; i++) in[i] = inv.getStackInSlot(i);
                boolean found = false; int at = 0, k = 0;
                for (ItemStack s : TierRecipeManager.matchingOutputs(tier, in)) { if (s.getItem() == want.getItem()) { found = true; at = k; } k++; }
                if (!found) { bad("tier " + tier + " " + want + " does not come out of its own parts"); continue; }
                if (!crafted.add(want.getItem())) continue;
                Container c = (Container) Traincraft.proxy.getServerGuiElement(gui[tier - 1], p, w, spot.getX(), spot.getY(), spot.getZ());
                inv.markDirty();
                for (int q = 0; q < at / 8; q++) { c.enchantItem(p, 1); inv.markDirty(); }
                c.detectAndSendChanges();
                p.inventory.clear(); p.inventory.setItemStack(ItemStack.EMPTY);
                boolean took = false;
                for (Slot s : c.inventorySlots) if (s.inventory == inv && s.getSlotIndex() >= 10 && s.getSlotIndex() < 18 && s.getStack().getItem() == want.getItem()) { c.slotClick(s.slotNumber, 0, ClickType.PICKUP, p); took = p.inventory.getItemStack().getItem() == want.getItem(); break; }
                if (!took) bad("tier " + tier + " " + want + " cannot be taken out of the table");
                else for (int i = 0; i < 10; i++) if (!inv.getStackInSlot(i).isEmpty()) { bad("tier " + tier + " " + want + " leaves " + inv.getStackInSlot(i) + " in slot " + i); break; }
            }
        }
        part("assembly table recipes", n);
        List<String> none = new ArrayList<>();
        for (EnumTrains t : EnumTrains.values()) if (!made.contains(t.getItem())) none.add(t.name());
        out.println("info trains without any recipe: " + none.size() + " " + none);
        n = 0;
        TileTrainWbench wb = place(BlockIDs.trainWorkbench, TileTrainWbench.class);
        for (Object o : TrainCraftingManager.getInstance().getRecipeList()) if (o instanceof ShapedTrainRecipes) {
            ShapedTrainRecipes r = (ShapedTrainRecipes) o; n++;
            for (int i = 0; i < 9; i++) inv(wb).setInventorySlotContents(i, ItemStack.EMPTY);
            for (int i = 0; i < r.recipeWidth * r.recipeHeight; i++) if (r.recipeItems[i] != null) {
                ItemStack s = r.recipeItems[i].copy(); if (s.isEmpty()) bad("train workbench " + r.getRecipeOutput() + ": part " + i + " does not exist"); s.setCount(1); if (s.getMetadata() == OreDictionary.WILDCARD_VALUE || s.getMetadata() < 0) s.setItemDamage(0);
                inv(wb).setInventorySlotContents(i % r.recipeWidth + i / r.recipeWidth * 3, s);
            }
            Container c = (Container) Traincraft.proxy.getServerGuiElement(GuiIDs.TRAIN_WORKBENCH, p, w, spot.getX(), spot.getY(), spot.getZ());
            c.detectAndSendChanges();
            if (c.getSlot(0).getStack().getItem() != r.getRecipeOutput().getItem()) bad("train workbench wants " + r.getRecipeOutput() + " but makes " + c.getSlot(0).getStack());
        }
        part("train workbench recipes", n);
    }

    static IInventory inv(Object o) { return (IInventory) o; }
    static void tick(TileEntity te, int n) { for (int i = 0; i < n; i++) ((ITickable) te).update(); }

    void machines() {
        int n = 0;
        for (Item i : new ArrayList<>(DistilRecipes.smelting().getSmeltingList().keySet())) {
            n++;
            TileEntityDistil d = place(BlockIDs.distilIdle, TileEntityDistil.class);
            inv(d).setInventorySlotContents(0, new ItemStack(i, 4, Block.getBlockFromItem(i) == BlockIDs.oreTC.block ? 1 : 0)); inv(d).setInventorySlotContents(1, new ItemStack(Items.COAL, 8));
            tick(d, 1000); d = (TileEntityDistil) w.getTileEntity(spot);
            if (d.getFluid() == null || d.getFluid().amount < 1000) { bad("distillation tower makes nothing of " + i.getRegistryName() + " " + d.getFluid()); continue; }
            FluidStack before = d.getFluid().copy();
            inv(d).setInventorySlotContents(2, new ItemStack(ItemIDs.emptyCanister.item, 1)); tick(d, 20); d = (TileEntityDistil) w.getTileEntity(spot);
            if (inv(d).getStackInSlot(4).isEmpty() || inv(d).getStackInSlot(4).getItem() == ItemIDs.emptyCanister.item) bad("distillation tower does not fill a canister, " + before + " slot " + inv(d).getStackInSlot(2) + " " + inv(d).getStackInSlot(4));
            IFluidHandler f = d.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, EnumFacing.UP);
            if (f == null || f.fill(new FluidStack(FluidRegistry.WATER, 100), false) != 0) bad("distillation tower fluid outlet");
        }
        part("distillation tower recipes", n);
        n = 0;
        for (OpenHearthFurnaceRecipe r : TrainCraftingManager.getInstance().getHearthFurnaceRecipeList()) {
            n++;
            TileEntityOpenHearthFurnace h = place(BlockIDs.openFurnaceIdle, TileEntityOpenHearthFurnace.class);
            for (int i = 0; i < 2; i++) { ItemStack s = r.getRecipe()[i].copy(); s.setCount(2); inv(h).setInventorySlotContents(i, s); }
            inv(h).setInventorySlotContents(2, new ItemStack(Items.LAVA_BUCKET));
            tick(h, r.getCooktime() * 2 + 50); h = (TileEntityOpenHearthFurnace) w.getTileEntity(spot);
            if (inv(h).getStackInSlot(3).getItem() != r.getCraftingResult().getItem()) bad("open hearth " + r.getRecipe()[0] + " + " + r.getRecipe()[1] + " gives " + inv(h).getStackInSlot(3) + " not " + r.getCraftingResult());
        }
        part("open hearth furnace recipes", n);
        n = 0;
        Object[][] g = {{BlockIDs.assemblyTableI, GuiIDs.CRAFTER_TIER_I}, {BlockIDs.assemblyTableII, GuiIDs.CRAFTER_TIER_II}, {BlockIDs.assemblyTableIII, GuiIDs.CRAFTER_TIER_III}, {BlockIDs.distilIdle, GuiIDs.DISTIL}, {BlockIDs.openFurnaceIdle, GuiIDs.OPEN_HEARTH_FURNACE}, {BlockIDs.trainWorkbench, GuiIDs.TRAIN_WORKBENCH}, {BlockIDs.generatorDiesel, GuiIDs.GENERATOR_DIESEL}};
        for (Object[] m : g) {
            n++; place((BlockIDs) m[0], TileEntity.class);
            Probe q = new Probe(w, null); q.setPosition(spot.getX() + .5, spot.getY() + 1, spot.getZ() + .5);
            ((BlockIDs) m[0]).block.onBlockActivated(w, spot, w.getBlockState(spot), q, EnumHand.MAIN_HAND, EnumFacing.UP, .5f, 1, .5f);
            if (q.menuId != (Integer) m[1]) { bad(m[0] + " opens menu " + q.menuId); continue; }
            Set<String> no = new LinkedHashSet<>();
            menu((Container) Traincraft.proxy.getServerGuiElement(q.menuId, q, w, spot.getX(), spot.getY(), spot.getZ()), q, no);
            for (String s : no) bad(m[0] + " " + s);
        }
        part("machine menus", n);
    }

    /** every block: place, neighbour change, click with an empty hand and with things in it, save, load, break */
    void blocks() {
        int n = 0;
        for (BlockIDs b : BlockIDs.values()) {
            if (b.block == null) continue;
            List<ItemStack> kinds = new ArrayList<>();
            if (b == BlockIDs.traincraftTrack) for (Tracks t : Tracks.values()) kinds.add(t.getOutput()); else kinds.add(new ItemStack(b.block));
            for (ItemStack kind : kinds) {
                n++;
                String name = b + (kind.hasTagCompound() ? " " + kind.getTagCompound() : "");
                try {
                    w.getChunk(spot); w.setBlockToAir(spot); w.setBlockState(spot.down(), Blocks.STONE.getDefaultState());
                    w.setBlockState(spot, b.block.getDefaultState(), 3);
                    b.block.onBlockPlacedBy(w, spot, w.getBlockState(spot), p, kind);
                    for (ItemStack hand : new ItemStack[]{ItemStack.EMPTY, new ItemStack(Items.STICK), new ItemStack(ItemIDs.stake.item), new ItemStack(Items.WATER_BUCKET)}) {
                        p.setHeldItem(EnumHand.MAIN_HAND, hand.copy());
                        if (w.getBlockState(spot).getBlock() == b.block) b.block.onBlockActivated(w, spot, w.getBlockState(spot), p, EnumHand.MAIN_HAND, EnumFacing.UP, .5f, 1, .5f);
                    }
                    w.notifyNeighborsOfStateChange(spot.down(), Blocks.STONE, false);
                    TileEntity te = w.getTileEntity(spot);
                    if (te instanceof ITickable) for (int i = 0; i < 60; i++) if (w.getTileEntity(spot) == te) ((ITickable) te).update();
                    if (te instanceof TileEntityTraincraftTrack) for (boolean pow : new boolean[]{false, true}) {   // carts of ours and of Minecraft over it
                        ITrackInst(te, pow);
                        List<net.minecraft.entity.item.EntityMinecart> carts = new ArrayList<>(); carts.add(new net.minecraft.entity.item.EntityMinecartEmpty(w, 9000.5, 5.1, 9000.5)); carts.add(EnumTrains.locoElectricVL10.getEntity(w, 9000.5, 5.1, 9000.5)); carts.add(new net.minecraft.entity.item.EntityMinecartEmpty(w, 9000.5, 5.1, 9000.5)); carts.add((net.minecraft.entity.item.EntityMinecart) EnumTrains.passengerCartBlue.getEntity(w, 9000.5, 5.1, 9000.5));
                        for (net.minecraft.entity.item.EntityMinecart m : carts) { m.motionX = 0.2; ((TileEntityTraincraftTrack) te).onMinecartPass(m); ((ITickable) te).update(); }
                    }
                    if (te != null) {
                        NBTTagCompound t = te.writeToNBT(new NBTTagCompound());
                        TileEntity again = TileEntity.create(w, t);
                        if (again == null) bad(name + ": does not come back from the save");
                        else { NBTTagCompound u = again.writeToNBT(new NBTTagCompound()); for (String k : t.getKeySet()) if (!t.getTag(k).equals(u.getTag(k))) { bad(name + ": saved " + t + " came back as " + u); break; } }
                        te.getUpdateTag(); te.getUpdatePacket();
                        for (EnumFacing f : EnumFacing.values()) { te.hasCapability(CapabilityEnergy.ENERGY, f); te.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, f); }
                    }
                    NonNullList<ItemStack> drops = NonNullList.create(); b.block.getDrops(drops, w, spot, w.getBlockState(spot), 0);
                    b.block.getPickBlock(w.getBlockState(spot), new RayTraceResult(new Vec3d(0, 0, 0), EnumFacing.UP, spot), w, spot, p);
                    w.destroyBlock(spot, true);
                } catch (Throwable t) { t.printStackTrace(); bad(name + ": " + t); }
            }
        }
        p.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY); w.setBlockToAir(spot);
        if (w.isAirBlock(BlockPos.ORIGIN)) bad("the block at 0, 0, 0 is gone");
        w.setBlockToAir(BlockPos.ORIGIN);   // as in the End or a void world: the track sweeps run with air there
        part("blocks placed, clicked, saved, broken", n);
    }

    static void ITrackInst(TileEntity te, boolean pow) { Object i = ((TileEntityTraincraftTrack) te).getTrackInstance(); if (i instanceof train.common.tracks.ITrackPowered) ((train.common.tracks.ITrackPowered) i).setPowered(pow); }

    /** generators give energy to a Forge energy machine beside them, and take diesel from a pipe */
    void power() {
        TileGeneratorDiesel g = place(BlockIDs.generatorDiesel, TileGeneratorDiesel.class);
        IFluidHandler f = g.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, EnumFacing.EAST);
        if (f == null || f.fill(new FluidStack(LiquidManager.diesel(), 5000), true) != 5000) bad("the diesel generator takes no diesel from a pipe");
        if (f != null && f.fill(new FluidStack(FluidRegistry.WATER, 1000), false) != 0) bad("the diesel generator takes water");
        g.powered = true;
        IEnergyStorage e = g.getCapability(CapabilityEnergy.ENERGY, EnumFacing.EAST);
        // a second generator beside it only gives, never takes; the locomotive below is the consumer
        int got = 0; for (int i = 0; i < 200; i++) { ((ITickable) g).update(); if (e != null) got += e.extractEnergy(1000, false); }
        if (got < 5000) bad("the diesel generator gives only " + got + " energy in 200 ticks");
        for (EnumTrains t : new EnumTrains[]{EnumTrains.locoElectricVL10}) {
            Locomotive l = (Locomotive) t.getEntity(w, spot.getX() + .5, spot.getY() + 2.5, spot.getZ() + .5);
            for (int i = 0; i < 40; i++) ((ITickable) g).update();
            int had = l.getFuel(); for (int i = 0; i < 20; i++) { ((Entity) l).setPosition(spot.getX() + .5, spot.getY() + 2.1, spot.getZ() + .5); ((Entity) l).ticksExisted++; ((Entity) l).onUpdate(); ((ITickable) g).update(); }
            if (l.getFuel() <= had) bad(t + " draws no energy from the block under the track, fuel " + l.getFuel());
            ((Entity) l).setDead();
        }
        // a locomotive and a tank car over a block with a tank (the generator's outlet is the plain Forge one), and somebody else's can
        g = place(BlockIDs.generatorDiesel, TileGeneratorDiesel.class); g.theTank.fill(new FluidStack(LiquidManager.diesel(), 20000), true);
        DieselTrain dl = null; for (EnumTrains t : EnumTrains.values()) if (dl == null && DieselTrain.class.isAssignableFrom(t.getEntityClass())) dl = (DieselTrain) t.getEntity(w, spot.getX() + .5, spot.getY() + 1.1, spot.getZ() + .5);
        dl.isLocoTurnedOn = true; int was = dl.getTank().getFluidAmount();
        for (int i = 0; i < 40; i++) { ((Entity) dl).setPosition(spot.getX() + .5, spot.getY() + 1.1, spot.getZ() + .5); ((Entity) dl).ticksExisted++; ((Entity) dl).onUpdate(); }
        if (dl.getTank().getFluidAmount() <= was) bad("a diesel locomotive draws nothing from the tank under it");
        w.setBlockToAir(spot); was = dl.getTank().getFluidAmount();
        LiquidTank car = (LiquidTank) EnumTrains.tankWagonUS.getEntity(w, spot.getX() + .5, spot.getY() + 1.1, spot.getZ() + 3.5); car.getTank().fill(new FluidStack(LiquidManager.diesel(), 5000), true); dl.cartLinked1 = car; dl.Link1 = car.getUniqueTrainID();
        for (int i = 0; i < 20; i++) { ((Entity) dl).setPosition(spot.getX() + .5, spot.getY() + 1.1, spot.getZ() + .5); ((Entity) dl).ticksExisted++; ((Entity) dl).onUpdate(); }
        if (car.getTank().getFluidAmount() >= 5000) bad("a diesel locomotive draws nothing from the tank car coupled to it, " + was + "->" + dl.getTank().getFluidAmount());
        ((Entity) car).setDead();
        ((Entity) dl).setDead();
        int n = 6; Item can = Item.getByNameOrId("immersiveengineering:jerrycan");
        if (can != null) {
            n++; ItemStack full = new ItemStack(can); net.minecraftforge.fluids.capability.IFluidHandlerItem h = FluidUtil.getFluidHandler(full); h.fill(new FluidStack(FluidRegistry.WATER, 10000), true); full = h.getContainer();
            LiquidTank c = (LiquidTank) EnumTrains.tankWagonUS.getEntity(w, spot.getX() + .5, spot.getY() + 4.1, spot.getZ() + .5); inv(c).setInventorySlotContents(0, full); run(c, 40);
            if (c.getTank().getFluidAmount() != 10000 || inv(c).getStackInSlot(1).getItem() != can || FluidUtil.getFluidContained(inv(c).getStackInSlot(1)) != null) bad("a jerrycan in a tank car: " + c.getTank().getFluidAmount() + " mB, slots " + inv(c).getStackInSlot(0) + " " + inv(c).getStackInSlot(1));
            ((Entity) c).setDead();
        }
        part("power and pipes", n);
        w.setBlockToAir(spot);
    }

    /** opens menus for a locomotive it is not really sitting in, and remembers which menu it was */
    static class Probe extends FakePlayer {
        int menuId = -1; Entity seat; int mx, my, mz;
        Probe(WorldServer w, Entity seat) { super(w, new GameProfile(UUID.nameUUIDFromBytes("probe".getBytes()), "probe")); this.seat = seat; capabilities.isCreativeMode = true; }
        @Override public void openGui(Object mod, int id, World w, int x, int y, int z) { menuId = id; mx = x; my = y; mz = z; }
        @Override public void setPositionAndUpdate(double x, double y, double z) { setPosition(x, y, z); }   // nobody is connected
        @Override public void dismountEntity(Entity e) {}
        @Override public Entity getRidingEntity() { return seat != null ? seat : super.getRidingEntity(); }
    }

    static int count(Container c, Item i) { int n = 0; for (Slot s : c.inventorySlots) if (s.getStack().getItem() == i) n += s.getStack().getCount(); return n; }

    /** shift-click things in and out of every slot: nothing may vanish, double or crash */
    static void menu(Container c, EntityPlayer q, Set<String> no) {
        if (c == null) { no.add("MENU-NULL"); return; }
        for (Slot s : c.inventorySlots) if (s.getStack() == null) { no.add("NULL-SLOT-" + s.slotNumber); return; }
        q.openContainer = c;
        for (ItemStack t : new ItemStack[]{new ItemStack(Items.COAL, 20), new ItemStack(Items.WATER_BUCKET), new ItemStack(Items.LAVA_BUCKET), new ItemStack(Items.REDSTONE, 64), new ItemStack(ItemIDs.diesel.item, 3), new ItemStack(Blocks.COBBLESTONE, 64), new ItemStack(Blocks.RAIL, 32), new ItemStack(Items.RECORD_13), new ItemStack(Items.IRON_SWORD)}) {
            try {
                q.inventory.clear(); q.inventory.setInventorySlotContents(9, t.copy());
                int at = -1; for (Slot s : c.inventorySlots) if (s.inventory == q.inventory && s.getSlotIndex() == 9) at = s.slotNumber;
                if (at < 0) { no.add("NO-PLAYER-SLOTS"); return; }
                int had = count(c, t.getItem());
                c.slotClick(at, 0, ClickType.QUICK_MOVE, q); c.detectAndSendChanges();
                int now = count(c, t.getItem());
                if (had != now) no.add("SHIFT-IN " + t.getItem().getRegistryName() + " " + had + "->" + now);
                for (Slot s : c.inventorySlots) if (s.inventory != q.inventory && !(s instanceof SlotCrafting) && s.getStack().getItem() == t.getItem()) c.slotClick(s.slotNumber, 0, ClickType.QUICK_MOVE, q);
                now = count(c, t.getItem());
                if (had != now) no.add("SHIFT-OUT " + t.getItem().getRegistryName() + " " + had + "->" + now);
                // by hand into the first slot that takes it, and out again
                q.inventory.clear(); q.inventory.setItemStack(t.copy());
                for (Slot s : c.inventorySlots) if (s.inventory != q.inventory && s.getStack().isEmpty() && s.isItemValid(t)) {
                    c.slotClick(s.slotNumber, 0, ClickType.PICKUP, q); int in = s.getStack().getCount() + q.inventory.getItemStack().getCount();
                    if (in != t.getCount()) no.add("PUT " + t.getItem().getRegistryName() + " slot " + s.slotNumber + " " + t.getCount() + "->" + in);
                    while (!s.getStack().isEmpty() && !q.inventory.getItemStack().isEmpty() && in-- > 0) c.slotClick(s.slotNumber, 1, ClickType.PICKUP, q);
                    s.putStack(ItemStack.EMPTY); break;
                }
            } catch (Throwable x) { x.printStackTrace(); no.add("MENU-CRASH " + t.getItem().getRegistryName() + " " + x); }
            q.inventory.setItemStack(ItemStack.EMPTY);
        }
        q.openContainer = q.inventoryContainer; q.inventory.clear();
    }

    /** one locomotive or car: dye, menu, fuel and tank slots, save and load */
    static void train(EntityRollingStock c, FakePlayer p, Set<String> no) {
        WorldServer w = (WorldServer) c.world;
        try {
            EnumTrains spec = null; for (EnumTrains t : EnumTrains.values()) if (t.getEntityClass() == c.getClass()) spec = t;
            // livery
            int was = c.getColor();
            if (spec.getColors() != null) for (byte col : spec.getColors()) {
                if (col < 16) { p.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(Items.DYE, 1, col)); c.processInitialInteract(p, EnumHand.MAIN_HAND); } else c.setColor(col);
                if (c.getColor() != col) no.add("DYE-" + col + "->" + c.getColor());
            }
            p.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY); c.setColor(was);
            // the menu
            Probe q = new Probe(w, c instanceof Locomotive ? c : null); q.setPosition(c.posX + 1, c.posY, c.posZ);
            Entity rider = c.riddenByEntity;
            if (c instanceof Locomotive) { c.riddenByEntity = q; c.pressKey(7); c.riddenByEntity = rider; } else c.processInitialInteract(q, EnumHand.MAIN_HAND);
            if (q.getRidingEntity() == c && !(c instanceof Locomotive)) { q.dismountRidingEntity(); q.seat = c; c.riddenByEntity = q; c.pressKey(7); c.riddenByEntity = rider; q.seat = null; }
            boolean store = c instanceof IInventory && ((IInventory) c).getSizeInventory() > 0;
            if (q.menuId < 0) { if (store) no.add("NO-MENU"); }
            else {
                if (!(c instanceof Locomotive) && q.my != -1) q.seat = c;
                Object m = Traincraft.proxy.getServerGuiElement(q.menuId, q, w, q.mx, q.my, q.mz);
                if (q.menuId != GuiIDs.JUKEBOX || m != null) menu((Container) m, q, no);
            }
            // fuel and tanks
            if (store) for (int i = 0; i < ((IInventory) c).getSizeInventory(); i++) ((IInventory) c).setInventorySlotContents(i, ItemStack.EMPTY);
            if (c instanceof SteamTrain) {
                ((IInventory) c).setInventorySlotContents(0, new ItemStack(Items.COAL, 5)); ((IInventory) c).setInventorySlotContents(1, new ItemStack(Items.WATER_BUCKET));
                int f = ((Locomotive) c).getFuel(), t = ((SteamTrain) c).getTank().getFluidAmount(); run(c, 60);
                if (((Locomotive) c).getFuel() <= f) no.add("NO-COAL " + f + "->" + ((Locomotive) c).getFuel());
                if (((SteamTrain) c).getTank().getFluidAmount() <= t) no.add("NO-WATER " + t + " max " + ((SteamTrain) c).getTank().getCapacity());
            } else if (c instanceof DieselTrain) {
                ((IInventory) c).setInventorySlotContents(0, new ItemStack(ItemIDs.diesel.item, 3)); int t = ((DieselTrain) c).getTank().getFluidAmount(); run(c, 60);
                if (((DieselTrain) c).getTank().getFluidAmount() <= t) no.add("NO-DIESEL " + t + " max " + ((DieselTrain) c).getTank().getCapacity());
                if (((Locomotive) c).getFuel() <= 0) no.add("DIESEL-NO-FUEL");
            } else if (c instanceof ElectricTrain) {
                ((IInventory) c).setInventorySlotContents(0, new ItemStack(Items.REDSTONE, 5)); int f = ((Locomotive) c).getFuel(); run(c, 30);
                if (((Locomotive) c).getFuel() <= f) no.add("NO-REDSTONE " + f);
            } else if (c instanceof Tender) {
                ((IInventory) c).setInventorySlotContents(0, new ItemStack(Items.WATER_BUCKET)); int t = ((Tender) c).getTank().getFluidAmount(); run(c, 60);
                if (((Tender) c).getTank().getFluidAmount() <= t) no.add("TENDER-NO-WATER " + t + " max " + ((Tender) c).getTank().getCapacity());
            } else if (c instanceof LiquidTank) {
                ((IInventory) c).setInventorySlotContents(0, new ItemStack(c instanceof EntityTankLava ? Items.LAVA_BUCKET : c.getClass().getSimpleName().contains("BUnit") ? ItemIDs.diesel.item : Items.WATER_BUCKET)); run(c, 60);
                if (((LiquidTank) c).getTank().getFluidAmount() < 1000) no.add("TANK-STAYS-EMPTY");
                IFluidHandler f = c.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, EnumFacing.UP);
                if (f == null || f.drain(500, false) == null) no.add("TANK-NO-PIPE");
            }
            // save and load
            if (store) { IInventory i = (IInventory) c; i.setInventorySlotContents(i.getSizeInventory() - 1, new ItemStack(Blocks.COBBLESTONE, 7)); }
            if (spec.getColors() != null && spec.getColors().length > 1) c.setColor(spec.getColors()[1]);
            NBTTagCompound t = new NBTTagCompound(); if (!c.writeToNBTOptional(t)) { no.add("NOT-SAVED"); return; }
            EntityRollingStock e = (EntityRollingStock) EntityList.createEntityFromNBT((NBTTagCompound) t.copy(), w);
            if (e == null) { no.add("NOT-LOADED"); return; }
            if (e.getClass() != c.getClass() || e.getColor() != c.getColor() || e.getUniqueTrainID() != c.getUniqueTrainID() || e.getDistanceSq(c) > 1e-4) no.add("LOADED-DIFFERENT colour " + c.getColor() + "->" + e.getColor() + " id " + c.getUniqueTrainID() + "->" + e.getUniqueTrainID());
            if (store) for (int i = 0; i < ((IInventory) c).getSizeInventory(); i++) if (!ItemStack.areItemStacksEqual(((IInventory) c).getStackInSlot(i), ((IInventory) e).getStackInSlot(i))) { no.add("LOADED-SLOT-" + i + " " + ((IInventory) c).getStackInSlot(i) + "->" + ((IInventory) e).getStackInSlot(i)); break; }
            if (c instanceof Locomotive && ((Locomotive) c).getFuel() > 0 && ((Locomotive) e).fuelTrain <= 0 && !(c instanceof DieselTrain)) no.add("FUEL-LOST-ON-LOAD " + ((Locomotive) c).getFuel());
            FluidStack a = tank(c), b = tank(e); if (a != null && (b == null || b.amount != a.amount)) no.add("TANK-LOST-ON-LOAD");
            e.setDead();
            if (store) for (int i = 0; i < ((IInventory) c).getSizeInventory(); i++) ((IInventory) c).setInventorySlotContents(i, ItemStack.EMPTY);
        } catch (Throwable x) { x.printStackTrace(); no.add("CHECK-CRASH " + x + " " + (x.getStackTrace().length > 0 ? x.getStackTrace()[0] : "")); }
    }
    static FluidStack tank(EntityRollingStock c) { return c instanceof SteamTrain ? ((SteamTrain) c).getTank().getFluid() : c instanceof DieselTrain ? ((DieselTrain) c).getTank().getFluid() : c instanceof Tender ? ((Tender) c).getTank().getFluid() : c instanceof LiquidTank ? ((LiquidTank) c).getTank().getFluid() : null; }
    static void run(EntityRollingStock c, int n) { for (int i = 0; i < n; i++) { ((Entity) c).ticksExisted++; ((Entity) c).onUpdate(); } }
}
