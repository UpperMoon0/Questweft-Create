package dev.nstut.questweft.create;

import com.simibubi.create.content.logistics.box.PackageItem;
import com.simibubi.create.content.logistics.packagePort.postbox.PostboxBlockEntity;
import com.simibubi.create.content.trains.entity.Carriage;
import com.simibubi.create.content.trains.station.GlobalStation;
import dev.nstut.questweft.api.Metrics;
import dev.nstut.questweft.api.Processing;
import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.items.IItemHandler;

/** Live retained mail, deliberately separate from production and cumulative processing. */
public final class RailFreight {
    private record Receipt(UUID station, WeakReference<ItemStack> parcel, ItemStack snapshot) {}
    private static final Map<Carriage, RailLedger<ItemStack>> loads = new WeakHashMap<>();
    private static final Map<PostboxBlockEntity, Map<Integer, Receipt>> receipts = new WeakHashMap<>();

    private static final String DELIVERY = "questweft_create:rail_delivery";

    static void register() {
        Processing.registerSurrender(DELIVERY, "minecraft:item/chest_minecart");
        Metrics.register("questweft_create:rail_packages", "minecraft:item/minecart",
            (target, filter) -> retained(target, filter, true));
        Metrics.register("questweft_create:rail_items", "minecraft:item/chest_minecart",
            (target, filter) -> retained(target, filter, false));
    }

    private static boolean connected(PostboxBlockEntity box, GlobalStation station) {
        return box.getLevel() instanceof ServerLevel level && level.getServer().isSameThread()
            && !box.isRemoved() && station != null && station.id != null && !station.assembling
            && box.trackedGlobalStation.get() == station && station.getBlockEntityDimension() == level.dimension()
            && station.connectedPorts.containsKey(box.getBlockPos());
    }

    public static void travelled(Carriage carriage, double distance) {
        // Arrival can load parcels inside travel(), before the method returns its inbound distance.
        if (carriage.train == null || carriage.train.currentStation != null
                || carriage.train.invalid || carriage.train.derailed) return;
        var ledger = loads.get(carriage);
        if (ledger != null) ledger.travelled(distance);
    }

    public static void transferred(GlobalStation station, Carriage carriage, PostboxBlockEntity box,
            int from, int to, ItemStack stack, boolean dispatch) {
        if (to < 0 || !connected(box, station) || stack.getCount() != 1 || !PackageItem.isPackage(stack)) return;
        var train = station.getPresentTrain();
        if (train == null || train != carriage.train || train.invalid || train.derailed) return;
        var cargo = carriage.storage.getAllItems();
        if (cargo != carriage.storage.getMountedItems()) return;
        var endpoint = new RailLedger.Endpoint(station.id, GlobalPos.of(station.getBlockEntityDimension(), box.getBlockPos()));
        if (dispatch) {
            if (!box.inventory.getStackInSlot(from).isEmpty()) return;
            var loaded = cargo.getStackInSlot(to);
            if (ItemStack.matches(stack, loaded)) {
                loads.computeIfAbsent(carriage, key -> new RailLedger<>())
                    .dispatched(to, train.id, endpoint, loaded, loaded.copy());
            }
        } else {
            var ledger = loads.get(carriage);
            if (ledger == null || !cargo.getStackInSlot(from).isEmpty()) return;
            boolean accepted = ledger.received(from, train.id, endpoint, stack, ItemStack::matches);
            if (ledger.empty()) loads.remove(carriage);
            var delivered = box.inventory.getStackInSlot(to);
            if (accepted && ItemStack.matches(stack, delivered)) {
                if (surrender(station, box, to, delivered)) return;
                receipts.computeIfAbsent(box, key -> new HashMap<>())
                    .put(to, new Receipt(station.id, new WeakReference<>(delivered), delivered.copy()));
            }
        }
    }

    // Both the sender and the receiving station must explicitly opt in. A route wildcard
    // is insufficient to authorize consumption. Retained-stock objectives stay separate.
    private static boolean surrender(GlobalStation station, PostboxBlockEntity box, int slot, ItemStack delivered) {
        var port = station.connectedPorts.get(box.getBlockPos());
        if (port == null || !RailLedger.orderAddress(PackageItem.getAddress(delivered), port.address)) return false;
        var contents = PackageItem.getContents(delivered);
        ItemStack offered = ItemStack.EMPTY;
        for (int i = 0; i < contents.getSlots(); i++) {
            ItemStack part = contents.getStackInSlot(i);
            if (part.isEmpty()) continue;
            if (PackageItem.isPackage(part) || part.getCount() > part.getMaxStackSize()) return false;
            if (offered.isEmpty()) offered = part.copy();
            else if (ItemStack.isSameItemSameComponents(offered, part)) offered.grow(part.getCount());
            else return false;
        }
        if (offered.isEmpty()) return false;
        return Processing.surrender(box, DELIVERY, new Object(), offered, () -> {
            if (!connected(box, station) || box.inventory.getStackInSlot(slot) != delivered) return false;
            box.inventory.setStackInSlot(slot, ItemStack.EMPTY);
            box.setChanged(); // Refresh Create's offline mail mirror as well as the block.
            return true;
        });
    }

    public static void changed(PostboxBlockEntity box) {
        if (!(box.getLevel() instanceof ServerLevel level) || !level.getServer().isSameThread()) return;
        var slots = receipts.get(box);
        if (slots == null) return;
        slots.entrySet().removeIf(e -> box.inventory.getStackInSlot(e.getKey()) != e.getValue().parcel.get());
        if (slots.isEmpty()) receipts.remove(box);
    }

    static long retained(BlockEntity target, String filter, boolean packages) {
        if (!(target instanceof PostboxBlockEntity box)) return -1;
        var station = box.trackedGlobalStation.get();
        if (!connected(box, station)) return -1;
        var slots = receipts.get(box);
        if (slots == null) return -1;
        long count = 0;
        var iterator = slots.entrySet().iterator();
        while (iterator.hasNext()) {
            var entry = iterator.next();
            var receipt = entry.getValue();
            var parcel = box.inventory.getStackInSlot(entry.getKey());
            if (parcel != receipt.parcel.get() || !station.id.equals(receipt.station)
                    || !ItemStack.matches(parcel, receipt.snapshot)) {
                iterator.remove();
                continue;
            }
            var contents = PackageItem.getContents(parcel);
            for (int i = 0; i < contents.getSlots(); i++) {
                var item = contents.getStackInSlot(i);
                if (item.isEmpty() || PackageItem.isPackage(item)) continue;
                if (!filter.isEmpty() && !BuiltInRegistries.ITEM.getKey(item.getItem()).toString().equals(filter)) continue;
                count += packages ? 1 : item.getCount();
                if (packages) break;
            }
        }
        return slots.isEmpty() ? -1 : count;
    }

    /** Observe the single committed insertion without searching the entire carriage for a matching stack. */
    public static final class Insert implements IItemHandler {
        private final IItemHandler handler;
        public int slot = -1;
        public Insert(IItemHandler handler) { this.handler = handler; }
        public int getSlots() { return handler.getSlots(); }
        public ItemStack getStackInSlot(int i) { return handler.getStackInSlot(i); }
        public int getSlotLimit(int i) { return handler.getSlotLimit(i); }
        public boolean isItemValid(int i, ItemStack stack) { return handler.isItemValid(i, stack); }
        public ItemStack extractItem(int i, int n, boolean simulate) { return handler.extractItem(i, n, simulate); }
        public ItemStack insertItem(int i, ItemStack stack, boolean simulate) {
            boolean empty = handler.getStackInSlot(i).isEmpty();
            ItemStack result = handler.insertItem(i, stack, simulate);
            if (empty && !simulate && result.isEmpty()) slot = i;
            return result;
        }
    }
}
