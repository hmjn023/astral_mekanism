package astral_mekanism.patterns.gametest;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Consumer;
import java.util.stream.Stream;

import com.mojang.authlib.GameProfile;

import appeng.api.config.Actionable;
import appeng.api.config.CondenserOutput;
import appeng.api.crafting.PatternDetailsHelper;
import appeng.api.networking.IGridNode;
import appeng.api.networking.crafting.CalculationStrategy;
import appeng.api.networking.crafting.ICraftingPlan;
import appeng.api.networking.crafting.ICraftingSimulationRequester;
import appeng.api.networking.security.IActionSource;
import appeng.api.parts.PartHelper;
import appeng.api.stacks.AEFluidKey;
import appeng.api.stacks.AEItemKey;
import appeng.api.stacks.AEKey;
import appeng.api.stacks.GenericStack;
import appeng.api.stacks.KeyCounter;
import appeng.api.storage.cells.ICellWorkbenchItem;
import appeng.api.util.AEColor;
import appeng.blockentity.storage.DriveBlockEntity;
import appeng.core.definitions.AEBlocks;
import appeng.core.definitions.AEItems;
import appeng.core.definitions.AEParts;
import appeng.core.network.clientbound.PatternAccessTerminalPacket;
import appeng.helpers.InventoryAction;
import appeng.menu.implementations.PatternAccessTermMenu;
import appeng.menu.implementations.PriorityMenu;
import astral_mekanism.AMEConstants;
import astral_mekanism.patterns.block.blockentity.appliedmachine.prefab.BEAppliedPatternMachine;
import astral_mekanism.patterns.block.blockentity.appliedmachine.BEAppliedPatternProcessor.Kind;
import astral_mekanism.patterns.block.blockentity.appliedmachine.BEAppliedPatternTEP;
import astral_mekanism.patterns.block.blockentity.appliedmachine.BEAppliedPatternThermalMachine;
import astral_mekanism.block.blockentity.normalmachine.BEInterstellarAntineutronicMatterReconstructionApparatus;
import astral_mekanism.patterns.block.container.prefab.ContainerAppliedPatternMachine;
import astral_mekanism.patterns.registries.PatternDataComponents;
import astral_mekanism.registries.AMEGases;
import astral_mekanism.registries.AMEInfuseTypes;
import astral_mekanism.registries.AMEItems;
import astral_mekanism.patterns.registries.PatternMachines;
import astral_mekanism.recipes.recipe.AstralCraftingRecipe;
import fr.iglee42.evolvedmekanism.recipes.SolidificationRecipe;
import me.ramidzkh.mekae2.ae2.MekanismKey;
import mekanism.api.MekanismAPI;
import mekanism.api.SerializationConstants;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.attribute.ChemicalAttributes.Radiation;
import mekanism.api.energy.IEnergyConversionHelper;
import mekanism.api.heat.HeatAPI;
import mekanism.api.math.MathUtils;
import mekanism.api.security.SecurityMode;
import mekanism.api.RelativeSide;
import mekanism.common.capabilities.Capabilities;
import mekanism.common.config.MekanismConfig;
import mekanism.common.inventory.container.slot.VirtualInventoryContainerSlot;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.registries.MekanismChemicals;
import mekanism.common.registries.MekanismItems;
import mekanism.common.tile.component.config.DataType;
import mekanism.generators.common.registries.GeneratorsChemicals;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("astral_mekanism_patterns")
@PrefixGameTestTemplate(false)
public final class AppliedPatternMachineGameTests {
    private static final IActionSource SOURCE = IActionSource.empty();

    @GameTest(template = "empty")
    public static void patternMachineUpgradeRecipesMatchTheInstalledMods(GameTestHelper test) {
        var level = test.getLevel();
        var ifMachine = PatternMachines.PATTERN_PROCESSORS.get(Kind.IF_DISSOLUTION_CHAMBER);
        for (var machine : PatternMachines.MACHINES.getAllMachines()) {
            var id = AMEConstants.rl("crafting/" + machine.getName());
            var recipe = level.getRecipeManager().byKey(id).map(holder -> holder.value()).orElse(null);
            if (machine == ifMachine && !Kind.IF_DISSOLUTION_CHAMBER.isAvailable()) {
                test.assertTrue(recipe == null, "IF upgrade recipe loaded without Industrial Foregoing");
            } else {
                test.assertTrue(recipe instanceof CraftingRecipe
                                && recipe.getResultItem(level.registryAccess()).is(machine.asItem()),
                        "Missing upgrade recipe for " + machine.getName());
            }
        }
        test.succeed();
    }

    @GameTest(template = "empty")
    public static void crusherMenusAndPatternTerminalShareThePatternGrid(GameTestHelper test) {
        BlockPos machinePos = new BlockPos(2, 1, 2);
        test.setBlock(machinePos, PatternMachines.APPLIED_PATTERN_CRUSHER.getBlock());
        test.setBlock(machinePos.west(), AEBlocks.CREATIVE_ENERGY_CELL.block());
        BEAppliedPatternMachine machine = test.getBlockEntity(machinePos);

        var level = test.getLevel();
        var packets = new ArrayList<PatternAccessTerminalPacket>();
        var cookie = CommonListenerCookie.createInitial(new GameProfile(UUID.randomUUID(), "pattern-test"), false);
        var player = new ServerPlayer(level.getServer(), level, cookie.gameProfile(), ClientInformation.createDefault());
        player.connection = new ServerGamePacketListenerImpl(level.getServer(), new Connection(PacketFlow.SERVERBOUND),
                player, cookie) {
            @Override
            public void send(Packet<?> packet) {
                if (packet instanceof ClientboundCustomPayloadPacket custom
                        && custom.payload() instanceof PatternAccessTerminalPacket update) {
                    packets.add(update);
                }
            }
        };
        var terminalPos = test.absolutePos(machinePos.east());
        PartHelper.setPart(level, terminalPos, null, player, AEParts.GLASS_CABLE.item(AEColor.TRANSPARENT));
        var terminal = PartHelper.setPart(level, terminalPos, Direction.NORTH, player, AEParts.PATTERN_ACCESS_TERMINAL.get());
        test.assertTrue(terminal != null, "Pattern Access Terminal did not place");

        var cobblestone = new GenericStack(AEItemKey.of(Items.COBBLESTONE), 1);
        var gravel = AEItemKey.of(Items.GRAVEL);
        var pattern = PatternDetailsHelper.encodeProcessingPattern(List.of(cobblestone), List.of(new GenericStack(gravel, 1)));
        var wrongPattern = PatternDetailsHelper.encodeProcessingPattern(List.of(cobblestone),
                List.of(new GenericStack(AEItemKey.of(Items.SAND), 1)));

        test.startSequence()
                .thenWaitUntil(() -> test.assertTrue(terminal.getGridNode() != null && terminal.getGridNode().isActive()
                        && machine.getMainNode().isActive(), "Terminal or machine is still booting"))
                .thenExecute(() -> {
                    // The block and terminal must use the same slot.
                    test.assertTrue(machine.installPattern(pattern), "Could not install the existing pattern");
                    var menu = new PatternAccessTermMenu(1, player.getInventory(), terminal);
                    menu.broadcastChanges();
                    test.assertTrue(!packets.isEmpty(), "Terminal did not list the crusher");
                    var row = packets.getLast();
                    test.assertTrue(row.fullUpdate() && row.inventorySize() == 36
                            && ItemStack.matches(row.slots().get(0), pattern), "Terminal row is missing the installed pattern");

                    menu.setCarried(wrongPattern);
                    menu.doAction(player, InventoryAction.PICKUP_OR_SET_DOWN, 0, row.inventoryId());
                    test.assertTrue(ItemStack.matches(menu.getCarried(), wrongPattern), "Terminal accepted the wrong recipe");
                    menu.setCarried(ItemStack.EMPTY);
                    menu.doAction(player, InventoryAction.PICKUP_OR_SET_DOWN, 0, row.inventoryId());
                    test.assertTrue(ItemStack.matches(menu.getCarried(), pattern), "Terminal could not take the pattern");
                    test.assertTrue(machine.getAvailablePatterns().isEmpty(), "Removed pattern is still registered");
                    menu.doAction(player, InventoryAction.PICKUP_OR_SET_DOWN, 0, row.inventoryId());
                    test.assertTrue(menu.getCarried().isEmpty() && machine.getGrid().getCraftingService().isCraftable(gravel),
                            "Installing through the terminal did not register the recipe");

                    player.setPos(Vec3.atBottomCenterOf(machine.getBlockPos().above()));
                    test.useBlock(machinePos, player);
                    test.assertTrue(player.containerMenu instanceof ContainerAppliedPatternMachine
                            && !(player.containerMenu instanceof ContainerAppliedPatternMachine.Patterns),
                            "Right-click should start on the machine screen");
                    var machineMenu = (ContainerAppliedPatternMachine) player.containerMenu;
                    test.assertTrue(machineMenu.getInventoryContainerSlots().stream()
                            .allMatch(VirtualInventoryContainerSlot.class::isInstance),
                            "The normal machine screen should have no interactive processing slots");
                    test.assertTrue(!machineMenu.clickMenuButton(player, ContainerAppliedPatternMachine.CANCEL_PENDING_BATCHES),
                            "Cancel should only be available in the pattern view");
                    test.assertTrue(machineMenu.clickMenuButton(player, ContainerAppliedPatternMachine.SWITCH_VIEW),
                            "Failed to open the pattern tab");
                    test.assertTrue(player.containerMenu instanceof ContainerAppliedPatternMachine.Patterns,
                            "The tab sent the wrong menu");
                    var patternMenu = (ContainerAppliedPatternMachine.Patterns) player.containerMenu;
                    test.assertValueEqual(patternMenu.getInventoryContainerSlots().size(), 36, "Pattern slots");
                    var supplied = new KeyCounter();
                    supplied.add(cobblestone.what(), cobblestone.amount());
                    test.assertTrue(machine.pushPattern(machine.getAvailablePatterns().getFirst(), new KeyCounter[]{supplied}),
                            "No batch to cancel through the menu");
                    test.assertTrue(patternMenu.clickMenuButton(player, ContainerAppliedPatternMachine.CANCEL_PENDING_BATCHES),
                            "The pattern view did not cancel the pending batch");
                    test.assertValueEqual(GenericStack.unwrapItemStack(machine.getPendingReturnStack(0)), cobblestone,
                            "Ingredient queued for refund by the button");
                    var lastSlot = patternMenu.getInventoryContainerSlots().getLast();
                    test.assertTrue(!lastSlot.mayPlace(wrongPattern), "Local tab accepted an incompatible pattern");
                    var sand = AEItemKey.of(Items.SAND);
                    var second = PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(gravel, 1)),
                            List.of(new GenericStack(sand, 1)));
                    patternMenu.setCarried(second.copy());
                    patternMenu.clicked(lastSlot.index, 0, ClickType.PICKUP, player);
                    test.assertTrue(patternMenu.getCarried().isEmpty()
                            && machine.getGrid().getCraftingService().isCraftable(sand),
                            "A second recipe did not register from the last pattern slot");
                    test.assertTrue(patternMenu.clickMenuButton(player, ContainerAppliedPatternMachine.TOGGLE_TERMINAL)
                            && !machine.isVisibleInTerminal(), "Terminal visibility did not toggle off");
                    test.assertTrue(patternMenu.clickMenuButton(player, ContainerAppliedPatternMachine.TOGGLE_TERMINAL)
                            && machine.isVisibleInTerminal(), "Terminal visibility did not toggle back on");
                    test.assertTrue(patternMenu.clickMenuButton(player, ContainerAppliedPatternMachine.OPEN_PRIORITY)
                            && player.containerMenu instanceof PriorityMenu, "AE2's priority screen did not open");
                    var priorityMenu = (PriorityMenu) player.containerMenu;
                    priorityMenu.setPriority(17);
                    test.assertValueEqual(machine.getPatternPriority(), 17, "Crafting priority");
                    machine.returnToMainMenu(player, priorityMenu);
                    test.assertTrue(player.containerMenu instanceof ContainerAppliedPatternMachine.Patterns,
                            "The priority screen did not return to the patterns");
                    test.assertTrue(player.containerMenu.clickMenuButton(player, ContainerAppliedPatternMachine.SWITCH_VIEW)
                            && player.containerMenu.getType() == machineMenu.getType(), "Failed to return to the machine view");

                    // Mock players do not have profile-cache entries.
                    var owner = test.makeMockPlayer(GameType.SURVIVAL);
                    var security = new CompoundTag();
                    security.putUUID(SerializationConstants.OWNER_UUID, owner.getUUID());
                    security.putInt(SerializationConstants.SECURITY_MODE, SecurityMode.PRIVATE.ordinal());
                    machine.getSecurity().deserialize(security, owner.registryAccess());
                    menu.broadcastChanges();
                    test.assertTrue(packets.stream()
                            .anyMatch(update -> ItemStack.matches(update.slots().getOrDefault(35, ItemStack.EMPTY), second)),
                            "The pattern terminal should receive the second recipe on the same ME grid");
                })
                .thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void appliedPatternCrusherProcessesOnlyTheCraftingOrder(GameTestHelper test) {
        runOrder(test, PatternMachines.APPLIED_PATTERN_CRUSHER.getBlock(),
                List.of(new GenericStack(AEItemKey.of(Items.COBBLESTONE), 64)),
                List.of(new GenericStack(AEItemKey.of(Items.GRAVEL), 64)), MekanismConfig.usage.crusher.get(), 200);
    }

    @GameTest(template = "empty")
    public static void appliedPatternCrusherFinishesConcurrentBatchesInOneTick(GameTestHelper test) {
        BlockPos machinePos = new BlockPos(2, 1, 2);
        BlockPos drivePos = machinePos.east();
        test.setBlock(machinePos, PatternMachines.APPLIED_PATTERN_CRUSHER.getBlock());
        test.setBlock(drivePos, AEBlocks.DRIVE.block());
        test.setBlock(drivePos.east(), AEBlocks.CREATIVE_ENERGY_CELL.block());
        BEAppliedPatternMachine machine = test.getBlockEntity(machinePos);
        DriveBlockEntity drive = test.getBlockEntity(drivePos);
        drive.getInternalInventory().setItemDirect(0, AEItems.ITEM_CELL_1K.stack());
        drive.getInternalInventory().setItemDirect(1, cell("appflux:fe_1k_cell"));

        var cobblestone = AEItemKey.of(Items.COBBLESTONE);
        var gravel = AEItemKey.of(Items.GRAVEL);
        var sand = AEItemKey.of(Items.SAND);
        var gravelPattern = PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(cobblestone, 1)),
                List.of(new GenericStack(gravel, 1)));
        var sandPattern = PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(gravel, 1)),
                List.of(new GenericStack(sand, 1)));
        var gravelInputs = new KeyCounter();
        gravelInputs.add(cobblestone, 1);
        var sandInputs = new KeyCounter();
        sandInputs.add(gravel, 1);
        long energy = operationEnergy(MekanismConfig.usage.crusher.get(), 200);

        test.startSequence()
                .thenWaitUntil(() -> test.assertTrue(machine.getMainNode().isActive(), "ME grid not ready"))
                .thenExecute(() -> {
                    test.assertTrue(machine.installPattern(gravelPattern) && machine.installPattern(sandPattern),
                            "Could not register both patterns");
                    var patterns = machine.getAvailablePatterns();
                    var makeGravel = patterns.get(0);
                    var makeSand = patterns.get(1);
                    supplyEnergy(test, machine, energy * 101);
                    for (int i = 0; i < 50; i++) {
                        test.assertTrue(machine.pushPattern(makeGravel, new KeyCounter[]{gravelInputs}),
                                "Gravel batch refused");
                        test.assertTrue(machine.pushPattern(makeSand, new KeyCounter[]{sandInputs}),
                                "Sand batch refused");
                    }
                    test.assertTrue(!machine.pushPattern(makeSand, new KeyCounter[]{gravelInputs}),
                            "An input from another recipe was accepted");
                    assertStored(test, machine, gravel, 0);
                    assertStored(test, machine, sand, 0);
                })
                .thenExecuteAfter(1, () -> {
                    assertStored(test, machine, gravel, 50);
                    assertStored(test, machine, sand, 50);
                    assertStored(test, machine, machine.feKey, energy);
                })
                .thenExecuteAfter(5, () -> {
                    assertStored(test, machine, gravel, 50);
                    assertStored(test, machine, sand, 50);
                    assertStored(test, machine, machine.feKey, energy);
                })
                .thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void appliedPatternCombinerProcessesBothIngredients(GameTestHelper test) {
        var obsidianDust = BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse("mekanism:dust_obsidian")).orElseThrow();
        // Encode the extra ingredient first to exercise AE2's unordered inputs.
        runOrder(test, PatternMachines.APPLIED_PATTERN_COMBINER.getBlock(),
                List.of(new GenericStack(AEItemKey.of(Items.COBBLED_DEEPSLATE), 2),
                        new GenericStack(AEItemKey.of(obsidianDust), 8)),
                List.of(new GenericStack(AEItemKey.of(Items.OBSIDIAN), 2)), MekanismConfig.usage.combiner.get(), 200);
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void appliedPatternCombinerRefundsBothIngredientsAfterReload(GameTestHelper test) {
        runProcessorOrder(test, PatternMachines.APPLIED_PATTERN_COMBINER.getBlock(),
                List.of(item("mekanism:dust_obsidian", 4), new GenericStack(AEItemKey.of(Items.COBBLED_DEEPSLATE), 1)),
                List.of(new GenericStack(AEItemKey.of(Items.OBSIDIAN), 1)),
                machine -> supplyEnergy(test, machine, operationEnergy(MekanismConfig.usage.combiner.get(), 200)));
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void appliedPatternPRCProcessesItemFluidAndChemical(GameTestHelper test) {
        runOrder(test, PatternMachines.APPLIED_PATTERN_PRC.getBlock(),
                List.of(new GenericStack(AEFluidKey.of(Fluids.WATER), 20),
                        new GenericStack(MekanismKey.of(MekanismChemicals.HYDROGEN.asStack(1)), 200),
                        new GenericStack(AEItemKey.of(MekanismItems.BIO_FUEL), 4)),
                List.of(new GenericStack(AEItemKey.of(MekanismItems.SUBSTRATE), 2),
                        new GenericStack(MekanismKey.of(MekanismChemicals.ETHENE.asStack(1)), 200)),
                MekanismConfig.usage.pressurizedReactionBase.get(), 100);
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void appliedPatternPRCCancellationReturnsOnlyUnusedIngredients(GameTestHelper test) {
        BlockPos machinePos = new BlockPos(2, 1, 2);
        BlockPos drivePos = machinePos.east();
        test.setBlock(machinePos, PatternMachines.APPLIED_PATTERN_PRC.getBlock());
        test.setBlock(drivePos, AEBlocks.DRIVE.block());
        test.setBlock(drivePos.above(), AEBlocks.DRIVE.block());
        test.setBlock(drivePos.east(), AEBlocks.CREATIVE_ENERGY_CELL.block());
        BEAppliedPatternMachine machine = test.getBlockEntity(machinePos);
        DriveBlockEntity drive = test.getBlockEntity(drivePos);
        DriveBlockEntity chemicalDrive = test.getBlockEntity(drivePos.above());
        drive.getInternalInventory().setItemDirect(0, AEItems.ITEM_CELL_1K.stack());
        drive.getInternalInventory().setItemDirect(1, cell("appflux:fe_1k_cell"));
        drive.getInternalInventory().setItemDirect(2, AEItems.FLUID_CELL_1K.stack());

        var bioFuel = AEItemKey.of(MekanismItems.BIO_FUEL);
        var water = AEFluidKey.of(Fluids.WATER);
        var hydrogen = MekanismKey.of(MekanismChemicals.HYDROGEN.asStack(1));
        var ethene = MekanismKey.of(MekanismChemicals.ETHENE.asStack(1));
        var substrate = AEItemKey.of(MekanismItems.SUBSTRATE);
        var pattern = PatternDetailsHelper.encodeProcessingPattern(
                List.of(new GenericStack(bioFuel, 6), new GenericStack(water, 30), new GenericStack(hydrogen, 300)),
                List.of(new GenericStack(substrate, 3), new GenericStack(ethene, 300)));
        var inputs = new KeyCounter();
        inputs.add(bioFuel, 6);
        inputs.add(water, 30);
        inputs.add(hydrogen, 300);
        long energy = operationEnergy(MekanismConfig.usage.pressurizedReactionBase.get(), 100);

        test.startSequence()
                .thenWaitUntil(() -> test.assertTrue(machine.getMainNode().isActive()
                        && chemicalDrive.getMainNode().isActive()
                        && chemicalDrive.getMainNode().getGrid() == machine.getGrid(), "ME grid not ready"))
                .thenExecute(() -> {
                    test.assertTrue(machine.installPattern(pattern), "Could not install PRC pattern");
                    var details = machine.getAvailablePatterns().getFirst();
                    test.assertTrue(machine.pushPattern(details, new KeyCounter[]{inputs}), "First batch refused");
                    test.assertTrue(machine.pushPattern(details, new KeyCounter[]{inputs}), "Second batch refused");
                    supplyEnergy(test, machine, energy);
                })
                .thenWaitUntil(() -> assertStored(test, machine, substrate, 1))
                .thenExecute(() -> {
                    test.assertValueEqual(machine.cancelPendingCrafts().batches(), 2, "Batches canceled");
                    test.assertValueEqual(machine.cancelPendingCrafts().batches(), 0, "Repeated cancellation");
                    assertStored(test, machine, machine.feKey, 0);
                    supplyEnergy(test, machine, energy);
                })
                .thenWaitUntil(() -> {
                    assertStored(test, machine, bioFuel, 10);
                    assertStored(test, machine, water, 50);
                })
                .thenExecute(() -> {
                    assertStored(test, machine, substrate, 1);
                    assertStored(test, machine, hydrogen, 0);
                    assertStored(test, machine, ethene, 0);
                    var registries = test.getLevel().registryAccess();
                    machine.loadWithComponents(machine.saveWithoutMetadata(registries), registries);
                    var stack = PatternMachines.APPLIED_PATTERN_PRC.getBlock().asItem().getDefaultInstance();
                    stack.applyComponents(machine.collectComponents());
                    machine.applyComponentsFromItemStack(ItemStack.parse(registries, stack.save(registries)).orElseThrow());
                    chemicalDrive.getInternalInventory().setItemDirect(0, cell("appmek:chemical_storage_cell_1k"));
                })
                .thenWaitUntil(() -> {
                    assertStored(test, machine, hydrogen, 500);
                    assertStored(test, machine, ethene, 100);
                })
                .thenExecuteAfter(5, () -> {
                    assertStored(test, machine, substrate, 1);
                    assertStored(test, machine, bioFuel, 10);
                    assertStored(test, machine, water, 50);
                    assertStored(test, machine, hydrogen, 500);
                    assertStored(test, machine, ethene, 100);
                    assertStored(test, machine, machine.feKey, energy);
                    test.assertTrue(machine.getPendingReturnStack(0).isEmpty(), "Returned stacks remained queued");
                })
                .thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void canceledIngredientsBypassWaitingCraftingCpus(GameTestHelper test) {
        BlockPos machinePos = new BlockPos(2, 1, 2);
        BlockPos drivePos = machinePos.east();
        test.setBlock(machinePos, PatternMachines.APPLIED_PATTERN_CRUSHER.getBlock());
        test.setBlock(drivePos, AEBlocks.DRIVE.block());
        test.setBlock(drivePos.east(), AEBlocks.CREATIVE_ENERGY_CELL.block());
        test.setBlock(drivePos.south(), AEBlocks.CRAFTING_STORAGE_1K.block());
        BEAppliedPatternMachine machine = test.getBlockEntity(machinePos);
        DriveBlockEntity drive = test.getBlockEntity(drivePos);
        drive.getInternalInventory().setItemDirect(0, AEItems.ITEM_CELL_1K.stack());

        var cobblestone = AEItemKey.of(Items.COBBLESTONE);
        var gravel = AEItemKey.of(Items.GRAVEL);
        var sand = AEItemKey.of(Items.SAND);
        var makeGravel = PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(cobblestone, 1)),
                List.of(new GenericStack(gravel, 1)));
        var makeSand = PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(gravel, 1)),
                List.of(new GenericStack(sand, 1)));
        var plan = new AtomicReference<Future<ICraftingPlan>>();
        var playerSource = IActionSource.ofPlayer(test.makeMockPlayer(GameType.SURVIVAL));
        var requester = new ICraftingSimulationRequester() {
            @Override
            public IActionSource getActionSource() {
                return playerSource;
            }

            @Override
            public IGridNode getGridNode() {
                return machine.getMainNode().getNode();
            }
        };
        test.startSequence()
                .thenWaitUntil(() -> test.assertTrue(machine.getMainNode().isActive()
                        && !machine.getGrid().getCraftingService().getCpus().isEmpty(), "ME grid or CPU not ready"))
                .thenExecute(() -> {
                    test.assertTrue(machine.installPattern(makeGravel) && machine.installPattern(makeSand),
                            "Could not install crusher patterns");
                    test.assertValueEqual(machine.getMeStorage().insert(cobblestone, 1, Actionable.MODULATE, SOURCE),
                            1L, "Stock cobblestone");
                })
                .thenExecuteAfter(5, () -> plan.set(machine.getGrid().getCraftingService().beginCraftingCalculation(
                        test.getLevel(), requester, gravel, 1, CalculationStrategy.REPORT_MISSING_ITEMS)))
                .thenWaitUntil(() -> test.assertTrue(plan.get().isDone(), "Waiting for crafting plan"))
                .thenExecute(() -> {
                    var submitted = machine.getGrid().getCraftingService().submitJob(plan.get().resultNow(),
                            null, null, true, playerSource);
                    test.assertTrue(submitted.successful(), "Could not submit crafting job");
                })
                .thenWaitUntil(() -> test.assertValueEqual(machine.getGrid().getCraftingService().getRequestedAmount(gravel),
                        1L, "CPU waiting for gravel"))
                .thenExecute(() -> {
                    var inputs = new KeyCounter();
                    inputs.add(gravel, 1);
                    test.assertTrue(machine.pushPattern(machine.getAvailablePatterns().getLast(), new KeyCounter[]{inputs}),
                            "Sand batch refused");
                    test.assertValueEqual(machine.cancelPendingCrafts().batches(), 2, "Batches canceled");
                })
                .thenWaitUntil(() -> {
                    assertStored(test, machine, cobblestone, 1);
                    assertStored(test, machine, gravel, 1);
                })
                .thenExecute(() -> {
                    var crafting = machine.getGrid().getCraftingService();
                    test.assertValueEqual(crafting.getRequestedAmount(gravel), 1L, "Refund was credited to the CPU");
                    crafting.getCpus().iterator().next().cancelJob();
                })
                .thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void appliedPatternPRCPreservesBlockedChemicalOutput(GameTestHelper test) {
        BlockPos machinePos = new BlockPos(2, 1, 2);
        BlockPos drivePos = machinePos.east();
        test.setBlock(machinePos, PatternMachines.APPLIED_PATTERN_PRC.getBlock());
        test.setBlock(drivePos, AEBlocks.DRIVE.block());
        test.setBlock(drivePos.above(), AEBlocks.DRIVE.block());
        test.setBlock(drivePos.east(), AEBlocks.CREATIVE_ENERGY_CELL.block());
        BEAppliedPatternMachine machine = test.getBlockEntity(machinePos);
        DriveBlockEntity drive = test.getBlockEntity(drivePos);
        DriveBlockEntity chemicalDrive = test.getBlockEntity(drivePos.above());
        drive.getInternalInventory().setItemDirect(0, AEItems.ITEM_CELL_1K.stack());
        drive.getInternalInventory().setItemDirect(1, cell("appflux:fe_1k_cell"));

        var bioFuel = AEItemKey.of(MekanismItems.BIO_FUEL);
        var water = AEFluidKey.of(Fluids.WATER);
        var hydrogen = MekanismKey.of(MekanismChemicals.HYDROGEN.asStack(1));
        var ethene = MekanismKey.of(MekanismChemicals.ETHENE.asStack(1));
        var substrate = AEItemKey.of(MekanismItems.SUBSTRATE);
        var pattern = PatternDetailsHelper.encodeProcessingPattern(
                List.of(new GenericStack(bioFuel, 2), new GenericStack(water, 10), new GenericStack(hydrogen, 100)),
                List.of(new GenericStack(ethene, 100), new GenericStack(substrate, 1)));
        var counters = new KeyCounter();
        counters.add(bioFuel, 2);
        counters.add(water, 10);
        counters.add(hydrogen, 100);
        long energy = operationEnergy(MekanismConfig.usage.pressurizedReactionBase.get(), 100);

        test.startSequence()
                .thenWaitUntil(() -> test.assertTrue(machine.getMainNode().isActive()
                        && chemicalDrive.getMainNode().isActive()
                        && chemicalDrive.getMainNode().getGrid() == machine.getGrid(), "ME grid not ready"))
                .thenExecute(() -> {
                    test.assertTrue(machine.installPattern(pattern), "Chemical-primary pattern did not register");
                    supplyEnergy(test, machine, energy * 2);
                    var details = machine.getAvailablePatterns().getFirst();
                    test.assertTrue(machine.pushPattern(details, new KeyCounter[]{counters}), "Machine refused the batch");
                })
                .thenWaitUntil(() -> assertStored(test, machine, substrate, 1))
                .thenExecute(() -> {
                    var expected = new GenericStack(ethene, 100);
                    test.assertTrue(!machine.isBusy(), "Undelivered gas locked the machine");
                    test.assertValueEqual(GenericStack.unwrapItemStack(machine.getPendingReturnStack(0)), expected,
                            "Buffered ethene");
                    var registries = test.getLevel().registryAccess();
                    var legacy = machine.saveWithoutMetadata(registries);
                    legacy.put("pending_craft", legacy.getList("pending_craft", Tag.TAG_COMPOUND).getCompound(0));
                    machine.loadWithComponents(legacy, registries);
                    test.assertValueEqual(GenericStack.unwrapItemStack(machine.getPendingReturnStack(0)), expected,
                            "Buffered ethene from the old save format");
                    test.assertTrue(machine.pushPattern(machine.getAvailablePatterns().getFirst(), new KeyCounter[]{counters}),
                            "Second batch refused with an undelivered chemical");
                    var saved = machine.saveWithoutMetadata(registries);
                    saved.getList("pending_craft", Tag.TAG_COMPOUND).getCompound(0).remove("inputs_per_operation");
                    machine.loadWithComponents(saved, registries);
                    var cancellation = machine.cancelPendingCrafts();
                    test.assertTrue(cancellation.batches() == 0 && cancellation.hasLegacyBatches(),
                            "A legacy batch without ingredient data was canceled");
                    var stack = PatternMachines.APPLIED_PATTERN_PRC.getBlock().asItem().getDefaultInstance();
                    stack.applyComponents(machine.collectComponents());
                    test.assertValueEqual(stack.get(PatternDataComponents.PENDING_PATTERN_CRAFT).size(), 2,
                            "Queued and buffered batches from the world save");
                    machine.applyComponentsFromItemStack(ItemStack.parse(registries, stack.save(registries)).orElseThrow());
                    test.assertValueEqual(machine.collectComponents().get(PatternDataComponents.PENDING_PATTERN_CRAFT.get()).size(), 2,
                            "Queued and buffered batches from the machine item");
                    test.assertValueEqual(GenericStack.unwrapItemStack(machine.getPendingReturnStack(0)), expected,
                            "Buffered ethene after reload");
                })
                .thenWaitUntil(() -> assertStored(test, machine, substrate, 2))
                .thenExecute(() -> {
                    assertStored(test, machine, machine.feKey, 0);
                    test.assertValueEqual(GenericStack.unwrapItemStack(machine.getPendingReturnStack(1)),
                            new GenericStack(ethene, 100), "Second buffered ethene batch");
                })
                .thenExecuteAfter(5, () -> {
                    assertStored(test, machine, substrate, 2);
                    chemicalDrive.getInternalInventory().setItemDirect(0, cell("appmek:chemical_storage_cell_1k"));
                })
                .thenWaitUntil(() -> assertStored(test, machine, ethene, 200))
                .thenExecuteAfter(5, () -> {
                    test.assertTrue(machine.getPendingReturnStack(0).isEmpty(), "Returned gas stayed in the buffer");
                    assertStored(test, machine, substrate, 2);
                    assertStored(test, machine, ethene, 200);
                    assertStored(test, machine, machine.feKey, 0);
                })
                .thenSucceed();
    }

    @GameTestGenerator
    public static Collection<TestFunction> processorOrdersAndRefunds() {
        var brine = chemical(MekanismChemicals.BRINE.asStack(1), 1);
        var liquidBrine = new GenericStack(AEFluidKey.of(BuiltInRegistries.FLUID.get(ResourceLocation.parse("mekanism:brine"))), 1);
        var uranium = chemical(MekanismChemicals.URANIUM_HEXAFLUORIDE.asStack(1), 1);
        var fissileFuel = chemical(MekanismChemicals.FISSILE_FUEL.asStack(1), 1);
        var polonium = chemical(MekanismChemicals.POLONIUM.asStack(1), 1_000);
        return List.of(
                processorTest(Kind.CHARGER, "", List.of(new GenericStack(AEItemKey.of(AMEItems.CRYSTAL_ANTIMATTER), 1)),
                        List.of(new GenericStack(AEItemKey.of(AMEItems.CRYSTAL_ANTIMATTER_CHARGED), 1))),
                processorTest(Kind.CHEMICAL_OXIDIZER, "", List.of(new GenericStack(AEItemKey.of(Items.CHARCOAL), 1)),
                        List.of(chemical(MekanismChemicals.CARBON.asStack(1), 20))),
                processorTest(Kind.CRYSTALLIZER, "", List.of(chemical(AMEInfuseTypes.XP.asStack(1), 128_000)),
                        List.of(new GenericStack(AEItemKey.of(AMEItems.XP_CRYSTAL), 1))),
                processorTest(Kind.ELECTROLYTIC_SEPARATOR, "", List.of(new GenericStack(AEFluidKey.of(Fluids.WATER), 2)),
                        List.of(chemical(MekanismChemicals.HYDROGEN.asStack(1), 2), chemical(MekanismChemicals.OXYGEN.asStack(1), 1))),
                processorTest(Kind.ENRICHMENT_CHAMBER, "", List.of(new GenericStack(AEItemKey.of(Items.RAW_IRON), 3)),
                        List.of(new GenericStack(AEItemKey.of(cell("mekanism:dust_iron")), 4))),
                processorTest(Kind.ISOTOPIC_CENTRIFUGE, "", List.of(uranium), List.of(fissileFuel)),
                processorTest(Kind.NEUTRON_ACTIVATOR, "", List.of(chemical(MekanismChemicals.LITHIUM.asStack(1), 1)),
                        List.of(chemical(GeneratorsChemicals.TRITIUM.asStack(1), 1))),
                processorTest(Kind.ROTARY_CONDENSENTRATOR, "_condensing", List.of(brine), List.of(liquidBrine)),
                processorTest(Kind.ROTARY_CONDENSENTRATOR, "_decondensing", List.of(liquidBrine), List.of(brine)),
                processorTest(Kind.SMELTER, "", List.of(new GenericStack(AEItemKey.of(Items.RAW_GOLD), 1)),
                        List.of(new GenericStack(AEItemKey.of(Items.GOLD_INGOT), 1), chemical(AMEInfuseTypes.XP.asStack(1), 100))),
                processorTest(Kind.SPS, "", List.of(polonium), List.of(chemical(MekanismChemicals.ANTIMATTER.asStack(1), 1))),
                processorTest(Kind.CHEMICAL_INJECTION_CHAMBER, "",
                        List.of(chemical(MekanismChemicals.HYDROGEN_CHLORIDE.asStack(1), 20), new GenericStack(AEItemKey.of(Items.IRON_ORE), 1)),
                        List.of(new GenericStack(AEItemKey.of(cell("mekanism:shard_iron")), 4))),
                processorTest(Kind.OSMIUM_COMPRESSOR, "",
                        List.of(new GenericStack(AEItemKey.of(Items.GLOWSTONE_DUST), 1), chemical(MekanismChemicals.OSMIUM.asStack(1), 200)),
                        List.of(new GenericStack(AEItemKey.of(cell("mekanism:ingot_refined_glowstone")), 1))),
                processorTest(Kind.PURIFICATION_CHAMBER, "",
                        List.of(new GenericStack(AEItemKey.of(Items.IRON_ORE), 1), chemical(MekanismChemicals.OXYGEN.asStack(1), 20)),
                        List.of(new GenericStack(AEItemKey.of(cell("mekanism:clump_iron")), 3))),
                processorTest(Kind.METALLURGIC_INFUSER, "",
                        List.of(new GenericStack(AEItemKey.of(Items.REDSTONE), 1), chemical("mekanism:gold", 80)),
                        List.of(new GenericStack(AEItemKey.of(AMEItems.GOLDEN_REDSTONE), 1))),
                processorTest(Kind.CHEMICAL_INFUSER, "",
                        List.of(chemical(MekanismChemicals.SULFUR_TRIOXIDE.asStack(1), 1), chemical(MekanismChemicals.SULFURIC_ACID.asStack(1), 1)),
                        List.of(chemical(AMEGases.OLEUM.asStack(1), 1))),
                processorTest(Kind.CHEMICAL_WASHER, "",
                        List.of(new GenericStack(AEFluidKey.of(Fluids.WATER), 5), chemical("mekanism:dirty_iron", 1)),
                        List.of(chemical("mekanism:clean_iron", 1))),
                processorTest(Kind.DISSOLUTION_CHAMBER, "",
                        List.of(new GenericStack(AEItemKey.of(Items.NETHER_STAR), 1), chemical(AMEGases.AQUA_REGIA.asStack(1), 10)),
                        List.of(chemical(AMEGases.ASTRAL_ETHER.asStack(1), 1_000))),
                processorTest(Kind.ANTIPROTONIC_NUCLEOSYNTHESIZER, "",
                        List.of(new GenericStack(AEItemKey.of(Items.CLAY), 1), chemical(MekanismChemicals.ANTIMATTER.asStack(1), 5)),
                        List.of(new GenericStack(AEItemKey.of(Items.SOUL_SOIL), 1))),
                processorTest(Kind.PRECISION_SAWMILL, "", List.of(new GenericStack(AEItemKey.of(Items.OAK_LOG), 4)),
                        List.of(new GenericStack(AEItemKey.of(Items.OAK_PLANKS), 24), item("mekanism:sawdust", 1))),
                processorTest(Kind.FLUID_INFUSER, "", List.of(new GenericStack(AEFluidKey.of(Fluids.WATER), 10),
                        new GenericStack(AEFluidKey.of(Fluids.LAVA), 1_000)),
                        List.of(new GenericStack(fluidKey("evolvedmekanism:molten_obsidian"), 810))),
                processorTest(Kind.INFUSING_CONDENSENTRATOR, "", List.of(chemical(AMEInfuseTypes.XP.asStack(1), 100_000),
                        chemical(MekanismChemicals.SODIUM.asStack(1), 10)),
                        List.of(new GenericStack(fluidKey("astral_mekanism:wisdom_rivulet"), 1))),
                processorTest(Kind.ALLOYER, "", List.of(item("ae2:printed_silicon", 1),
                        item("ae2:printed_calculation_processor", 1), new GenericStack(AEItemKey.of(Items.REDSTONE), 1)),
                        List.of(item("ae2:calculation_processor", 1))),
                processorTest(Kind.CHEMIXER, "", List.of(chemical(AMEGases.ASTRAL_ETHER.asStack(1), 1_000),
                        item("ae2:singularity", 16), new GenericStack(AEItemKey.of(Items.DIAMOND), 1)),
                        List.of(item("astral_mekanism:astral_diamond", 1))),
                processorTest(Kind.APT, "", List.of(new GenericStack(AEItemKey.of(Items.GOLD_INGOT), 1),
                        chemical(MekanismChemicals.SPENT_NUCLEAR_WASTE.asStack(1), 100)),
                        List.of(item("evolvedmekanism:ingot_better_gold", 1))),
                processorTest(Kind.RADIATION_IRRADIATOR, "", List.of(item("mekanismelements:pellet_neutron_source", 3),
                        chemical(MekanismChemicals.FISSILE_FUEL.asStack(1), 100)),
                        List.of(chemical(MekanismChemicals.NUCLEAR_WASTE.asStack(1), 10))),
                processorTest(Kind.REACTION_CHAMBER, "_item", List.of(new GenericStack(AEFluidKey.of(Fluids.WATER), 500),
                        item("ae2:charged_certus_quartz_crystal", 16), new GenericStack(AEItemKey.of(Items.REDSTONE), 16),
                        new GenericStack(AEItemKey.of(Items.QUARTZ), 16)), List.of(item("ae2:fluix_crystal", 64))),
                processorTest(Kind.REACTION_CHAMBER, "_fluid", List.of(item("advanced_ae:quantum_infused_dust", 1),
                        new GenericStack(AEFluidKey.of(Fluids.WATER), 4_000)),
                        List.of(new GenericStack(fluidKey("advanced_ae:quantum_infusion_source"), 1_000))),
                processorTest(Kind.MEKANICAL_INSCRIBER, "_press", List.of(item("ae2:printed_silicon", 1),
                        item("ae2:printed_calculation_processor", 1), new GenericStack(AEItemKey.of(Items.REDSTONE), 1)),
                        List.of(item("ae2:calculation_processor", 1))),
                processorTest(Kind.MEKANICAL_INSCRIBER, "_inscribe", List.of(item("ae2:silicon", 1), item("ae2:silicon_press", 1)),
                        List.of(item("ae2:printed_silicon", 1), item("ae2:silicon_press", 1))),
                processorTest(Kind.COMPOSTER, "", List.of(new GenericStack(AEItemKey.of(Items.WHEAT), 10)),
                        List.of(new GenericStack(AEItemKey.of(Items.BONE_MEAL), 1))),
                processorTest(Kind.ITEM_COMPRESSOR, "", List.of(new GenericStack(AEItemKey.of(Items.IRON_INGOT), 9)),
                        List.of(new GenericStack(AEItemKey.of(Items.IRON_BLOCK), 1))),
                processorTest(Kind.ITEM_UNZIPPER, "", List.of(new GenericStack(AEItemKey.of(Items.IRON_BLOCK), 1)),
                        List.of(new GenericStack(AEItemKey.of(Items.IRON_INGOT), 9))),
                processorTest(Kind.GAS_CONVERTER, "", List.of(chemical("mekanismelements:aqua_regia", 1)),
                        List.of(chemical(AMEGases.AQUA_REGIA.asStack(1), 1))),
                processorTest(Kind.GAS_SYNTHESIZER, "", List.of(new GenericStack(AEItemKey.of(Items.FLINT), 1)),
                        List.of(chemical(MekanismChemicals.OXYGEN.asStack(1), 10))),
                processorTest(Kind.INFUSE_SYNTHESIZER, "", List.of(new GenericStack(AEItemKey.of(Items.REDSTONE), 1)),
                        List.of(chemical("mekanism:redstone", 10))),
                processorTest(Kind.TRANSFORMER, "_ae2", List.of(item("astral_mekanism:origin_alloy_ingot", 1),
                        new GenericStack(AEFluidKey.of(Fluids.LAVA), 1_000)),
                        List.of(item("astral_mekanism:autonomy_alloy_ingot", 1))),
                processorTest(Kind.PAINTING_MACHINE, "", List.of(new GenericStack(AEItemKey.of(Items.WHITE_WOOL), 1),
                        chemical("mekanism:red", 256)), List.of(new GenericStack(AEItemKey.of(Items.RED_WOOL), 1))),
                transformerCatalystTest());
    }

    @GameTest(template = "empty", timeoutTicks = 240)
    public static void matterCondenserCountsItemsAndFluidInTheSameBatch(GameTestHelper test) {
        var water = AEFluidKey.of(Fluids.WATER);
        var inputs = List.of(new GenericStack(AEItemKey.of(Items.COBBLESTONE), CondenserOutput.MATTER_BALLS.requiredPower - 1L),
                new GenericStack(water, water.getAmountPerOperation()));
        var outputs = List.of(new GenericStack(AEItemKey.of(AEItems.MATTER_BALL), 1));
        runProcessorOrder(test, PatternMachines.PATTERN_PROCESSORS.get(Kind.MATTER_CONDENSER).getBlock(), inputs, outputs, null);
    }

    private static TestFunction transformerCatalystTest() {
        var catalysts = List.of(new GenericStack(AEItemKey.of(Items.BUCKET), 1), item("mekanism:upgrade_filter", 1),
                item("mekanism:electric_pump", 1), new GenericStack(AEFluidKey.of(Fluids.WATER), 2_000));
        var outputs = new ArrayList<>(List.of(new GenericStack(fluidKey("mekanism:heavy_water"), 100)));
        outputs.addAll(catalysts);
        return processorTest(Kind.TRANSFORMER, "_catalysts", catalysts, outputs);
    }

    @GameTest(template = "empty", timeoutTicks = 240)
    public static void solidificationChamberReturnsItsMold(GameTestHelper test) {
        var recipe = (SolidificationRecipe) test.getLevel().getRecipeManager()
                .byKey(ResourceLocation.parse("evolvedmekanism:solidifying/iron/to_nugget")).orElseThrow().value();
        var mold = item("evolvedmekanism:mold_nugget", 1);
        var inputs = List.of(mold, new GenericStack(fluidKey("evolvedmekanism:molten_iron"), 10),
                new GenericStack(fluidKey("mekanism:oxygen"), 10));
        var outputs = new ArrayList<>(List.of(new GenericStack(AEItemKey.of(Items.IRON_NUGGET), 1)));
        if (recipe.shouldKeepItem()) {
            outputs.add(mold);
        }
        runProcessorOrder(test, PatternMachines.PATTERN_PROCESSORS.get(Kind.SOLIDIFICATION_CHAMBER).getBlock(), inputs, outputs,
                machine -> supplyEnergy(test, machine, 1_000_000_000));
    }

    static GenericStack item(String id, long amount) {
        return new GenericStack(AEItemKey.of(cell(id)), amount);
    }

    @GameTest(template = "empty", timeoutTicks = 500)
    public static void industrialForegoingDissolutionChamberProcessesEightItemInputs(GameTestHelper test) {
        var kind = Kind.IF_DISSOLUTION_CHAMBER;
        var block = PatternMachines.PATTERN_PROCESSORS.get(kind).getBlock();
        if (!kind.isAvailable()) {
            var pos = new BlockPos(2, 1, 2);
            test.setBlock(pos, block);
            BEAppliedPatternMachine machine = test.getBlockEntity(pos);
            var unrelatedPattern = PatternDetailsHelper.encodeProcessingPattern(
                    List.of(new GenericStack(AEItemKey.of(Items.COBBLESTONE), 1)),
                    List.of(new GenericStack(AEItemKey.of(Items.STONE), 1)));
            test.assertTrue(!machine.installPattern(unrelatedPattern), "IF machine accepted a pattern without IF");
            test.succeed();
            return;
        }
        var inputs = List.of(item("industrialforegoing:plastic", 2), item("industrialforegoing:machine_frame_pity", 1),
                item("minecraft:nether_brick", 2), item("minecraft:iron_ingot", 2),
                item("industrialforegoing:gold_gear", 1), new GenericStack(fluidKey("industrialforegoing:latex"), 250));
        runProcessorOrder(test, block, inputs, List.of(item("industrialforegoing:machine_frame_simple", 1)),
                machine -> supplyEnergy(test, machine, 100_000));
    }

    @GameTest(template = "empty", timeoutTicks = 400)
    public static void industrialForegoingDissolutionChamberProducesBothOutputs(GameTestHelper test) {
        var kind = Kind.IF_DISSOLUTION_CHAMBER;
        if (!kind.isAvailable()) {
            test.succeed();
            return;
        }
        var inputs = List.of(item("minecraft:glass_pane", 1),
                new GenericStack(fluidKey("industrialforegoing:pink_slime"), 300));
        var outputs = List.of(item("industrialforegoing:pink_slime", 1), new GenericStack(AEFluidKey.of(Fluids.WATER), 150));
        runProcessorOrder(test, PatternMachines.PATTERN_PROCESSORS.get(kind).getBlock(), inputs, outputs,
                machine -> supplyEnergy(test, machine, 100_000));
    }

    private static GenericStack chemical(ChemicalStack stack, long amount) {
        return new GenericStack(MekanismKey.of(stack), amount);
    }

    static GenericStack chemical(String id, long amount) {
        return chemical(new ChemicalStack(MekanismAPI.CHEMICAL_REGISTRY.get(ResourceLocation.parse(id)), 1), amount);
    }

    private static TestFunction processorTest(Kind kind, String suffix, List<GenericStack> inputs,
            List<GenericStack> outputs) {
        return new TestFunction("pattern_processors", "pattern_processor." + kind.id + suffix,
                "astral_mekanism_patterns:empty", 240, 0L, true,
                test -> runProcessorOrder(test, PatternMachines.PATTERN_PROCESSORS.get(kind).getBlock(), inputs, outputs,
                        kind.usesProcessingEnergy() ? machine -> supplyEnergy(test, machine, 1_000_000_000) : null));
    }

    @GameTest(template = "empty", timeoutTicks = 240)
    public static void thermalEvaporationResumesFromColdAndRefunds(GameTestHelper test) {
        var water = new GenericStack(AEFluidKey.of(Fluids.WATER), 10);
        var brine = new GenericStack(fluidKey("mekanism:brine"), 1);
        runProcessorOrder(test, PatternMachines.APPLIED_PATTERN_TEP.getBlock(), List.of(water), List.of(brine),
                machine -> setTemperature((BEAppliedPatternTEP) machine, HeatAPI.AMBIENT_TEMP + 50));
    }

    @GameTest(template = "empty", timeoutTicks = 240)
    public static void thermalizerResumesFromColdAndRefunds(GameTestHelper test) {
        var iron = new GenericStack(AEItemKey.of(Items.IRON_INGOT), 1);
        var moltenIron = new GenericStack(fluidKey("evolvedmekanism:molten_iron"), 90);
        runProcessorOrder(test, PatternMachines.APPLIED_PATTERN_THERMALIZER.getBlock(), List.of(iron), List.of(moltenIron),
                machine -> setTemperature((BEAppliedPatternThermalMachine) machine, 2_000));
    }

    @GameTest(template = "empty")
    public static void thermalEvaporationSharesTheRateAcrossBatches(GameTestHelper test) {
        var pos = new BlockPos(2, 1, 2);
        test.setBlock(pos, PatternMachines.APPLIED_PATTERN_TEP.getBlock());
        test.setBlock(pos.east(), AEBlocks.DRIVE.block());
        test.setBlock(pos.east(2), AEBlocks.CREATIVE_ENERGY_CELL.block());
        test.<DriveBlockEntity>getBlockEntity(pos.east()).getInternalInventory().setItemDirect(0, AEItems.FLUID_CELL_1K.stack());
        BEAppliedPatternTEP machine = test.getBlockEntity(pos);
        var water = AEFluidKey.of(Fluids.WATER);
        var brine = fluidKey("mekanism:brine");
        var lithium = fluidKey("mekanism:lithium");
        var waterPattern = PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(water, 20)),
                List.of(new GenericStack(brine, 2)));
        var brinePattern = PatternDetailsHelper.encodeProcessingPattern(List.of(new GenericStack(brine, 20)),
                List.of(new GenericStack(lithium, 2)));
        var waterInput = new KeyCounter();
        waterInput.add(water, 20);
        var brineInput = new KeyCounter();
        brineInput.add(brine, 20);

        test.startSequence().thenWaitUntil(() -> test.assertTrue(machine.getMainNode().isActive(), "ME grid not ready"))
                .thenExecute(() -> {
                    setTemperature(machine, HeatAPI.AMBIENT_TEMP);
                    var level = test.getLevel();
                    var absolutePos = test.absolutePos(pos);
                    var config = machine.getConfig();
                    config.getConfig(TransmissionType.HEAT).setDataType(DataType.OUTPUT, RelativeSide.BACK);
                    config.sideChanged(TransmissionType.HEAT, RelativeSide.BACK);
                    var heatSide = RelativeSide.BACK.getDirection(machine.getDirection());
                    test.assertTrue(level.getCapability(Capabilities.HEAT, absolutePos, heatSide) != null,
                            "The machine has no external heat connection");
                    test.assertTrue(level.getCapability(Capabilities.CONFIG_CARD, absolutePos, Direction.NORTH) != null,
                            "The machine does not support Mekanism configuration cards");
                    test.assertTrue(machine.installPattern(waterPattern), "Water pattern rejected");
                    test.assertTrue(machine.installPattern(brinePattern), "Brine pattern rejected");
                    var patterns = machine.getAvailablePatterns();
                    test.assertTrue(machine.pushPattern(patterns.getFirst(), new KeyCounter[]{waterInput}), "Water batch refused");
                    test.assertTrue(machine.pushPattern(patterns.getLast(), new KeyCounter[]{brineInput}), "Brine batch refused");
                })
                .thenExecuteAfter(5, () -> {
                    assertStored(test, machine, brine, 0);
                    assertStored(test, machine, lithium, 0);
                    setTemperature(machine, HeatAPI.AMBIENT_TEMP + 1.5 / MekanismConfig.general.evaporationTempMultiplier.get());
                })
                .thenWaitUntil(() -> assertStored(test, machine, brine, 1))
                .thenExecute(() -> {
                    assertStored(test, machine, lithium, 0);
                    setTemperature(machine, HeatAPI.AMBIENT_TEMP);
                    test.assertValueEqual(machine.cancelPendingCrafts().batches(), 2, "Partially completed batches canceled");
                })
                .thenWaitUntil(() -> {
                    assertStored(test, machine, water, 10);
                    assertStored(test, machine, brine, 21);
                    assertStored(test, machine, lithium, 0);
                    assertStored(test, machine, machine.feKey, 0);
                })
                .thenSucceed();
    }

    @GameTest(template = "empty", timeoutTicks = 280)
    public static void essentialCrafterProcessesAllTwentyFiveItemSlotsAndBothTanks(GameTestHelper test) {
        var level = test.getLevel();
        var recipe = (AstralCraftingRecipe) level.getRecipeManager()
                .byKey(ResourceLocation.parse("astral_mekanism:astral_crafting/other/fir_casing")).orElseThrow().value();
        var materials = new LinkedHashMap<AEKey, Long>();
        for (int slot = 0; slot < AstralCraftingRecipe.SLOT_COUNT; slot++) {
            var item = recipe.getInputItem(slot).getRepresentations().getFirst();
            materials.merge(AEItemKey.of(item), (long) item.getCount(), Long::sum);
        }
        var fluid = recipe.getInputFluid().getRepresentations().getFirst();
        materials.put(AEFluidKey.of(fluid), (long) fluid.getAmount());
        var chemical = recipe.getInputGas().getRepresentations().getFirst();
        materials.put(MekanismKey.of(chemical), chemical.getAmount());
        var inputs = materials.entrySet().stream().map(entry -> new GenericStack(entry.getKey(), entry.getValue())).toList();
        runProcessorOrder(test, PatternMachines.PATTERN_PROCESSORS.get(Kind.ESSENTIAL_CRAFTER).getBlock(), inputs,
                List.of(GenericStack.fromItemStack(recipe.getOutput())), machine -> supplyEnergy(test, machine, 100_000));
    }

    @GameTest(template = "empty", timeoutTicks = 230)
    public static void reconstructionCompletesMeOrders(GameTestHelper test) {
        runProcessorOrder(test, PatternMachines.PATTERN_PROCESSORS.get(Kind.MATTER_RECONSTRUCTION).getBlock(),
                reconstructionInputs(), reconstructionOutputs(), machine -> supplyEnergy(test, machine, reconstructionEnergyPerTick() * 4));
    }

    @GameTest(template = "empty", timeoutTicks = 150)
    public static void reconstructionPreservesItsElapsedWorkAndRefundsUnfinishedOperations(GameTestHelper test) {
        var position = new BlockPos(2, 1, 2);
        test.setBlock(position, PatternMachines.PATTERN_PROCESSORS.get(Kind.MATTER_RECONSTRUCTION).getBlock());
        test.setBlock(position.east(), AEBlocks.DRIVE.block());
        test.setBlock(position.east(2), AEBlocks.CREATIVE_ENERGY_CELL.block());
        var inventory = test.<DriveBlockEntity>getBlockEntity(position.east()).getInternalInventory();
        inventory.setItemDirect(0, AEItems.ITEM_CELL_1K.stack());
        inventory.setItemDirect(1, cell("appflux:fe_256m_cell"));
        inventory.setItemDirect(2, AEItems.FLUID_CELL_1K.stack());
        inventory.setItemDirect(3, cell("appmek:chemical_storage_cell_1k"));
        inventory.setItemDirect(4, cell("appflux:fe_256m_cell"));
        BEAppliedPatternMachine machine = test.getBlockEntity(position);
        var inputs = reconstructionInputs();
        var outputs = reconstructionOutputs();
        var counter = new KeyCounter();
        inputs.forEach(input -> counter.add(input.what(), input.amount()));
        var pattern = PatternDetailsHelper.encodeProcessingPattern(inputs, outputs);
        var registries = test.getLevel().registryAccess();
        long energy = reconstructionEnergyPerTick();

        test.startSequence().thenWaitUntil(() -> test.assertTrue(machine.getMainNode().isActive(), "ME grid not ready"))
                .thenExecute(() -> {
                    test.assertTrue(machine.installPattern(pattern), "Reconstruction pattern rejected");
                    var details = machine.getAvailablePatterns().getFirst();
                    test.assertTrue(machine.pushPattern(details, new KeyCounter[]{counter}), "First batch rejected");
                    test.assertTrue(machine.pushPattern(details, new KeyCounter[]{counter}), "Second batch rejected");
                    supplyEnergy(test, machine, energy * 2);
                })
                .thenWaitUntil(() -> {
                    var queue = machine.saveWithoutMetadata(registries).getList("pending_craft", Tag.TAG_COMPOUND);
                    test.assertValueEqual(queue.size(), 1, "Identical batches share one saved run");
                    var batch = queue.getCompound(0);
                    test.assertValueEqual(batch.getLong("copies"), 2L, "Both batches saved");
                    int ticks = batch.contains("ticks_remaining") ? batch.getInt("ticks_remaining") : 1;
                    test.assertValueEqual(ticks, 3, "Both batches share the expected progress");
                    assertStored(test, machine, machine.feKey, 0);
                })
                .thenExecuteAfter(4, () -> {
                    outputs.forEach(output -> assertStored(test, machine, output.what(), 0));
                    machine.loadWithComponents(machine.saveWithoutMetadata(registries), registries);
                    supplyEnergy(test, machine, energy * 4);
                })
                .thenWaitUntil(() -> {
                    var queue = machine.saveWithoutMetadata(registries).getList("pending_craft", Tag.TAG_COMPOUND);
                    test.assertValueEqual(queue.size(), 1, "Identical batches share one saved run");
                    var batch = queue.getCompound(0);
                    test.assertValueEqual(batch.getLong("copies"), 2L, "Both unfinished batches restored");
                    int ticks = batch.contains("ticks_remaining") ? batch.getInt("ticks_remaining") : 1;
                    test.assertValueEqual(ticks, 1, "Both batches share the expected progress");
                    assertStored(test, machine, machine.feKey, 0);
                })
                .thenExecute(() -> supplyEnergy(test, machine, energy))
                .thenWaitUntil(() -> outputs.forEach(output -> assertStored(test, machine, output.what(), output.amount())))
                .thenExecute(() -> test.assertValueEqual(machine.cancelPendingCrafts().batches(), 1, "One unfinished batch canceled"))
                .thenWaitUntil(() -> {
                    inputs.forEach(input -> assertStored(test, machine, input.what(), input.amount()));
                    outputs.forEach(output -> assertStored(test, machine, output.what(), output.amount()));
                })
                .thenSucceed();
    }

    private static List<GenericStack> reconstructionInputs() {
        return List.of(new GenericStack(AEItemKey.of(Items.WHEAT), 1), new GenericStack(AEFluidKey.of(Fluids.LAVA), 500),
                chemical(MekanismChemicals.HYDROGEN_CHLORIDE.asStack(1), 250));
    }

    private static List<GenericStack> reconstructionOutputs() {
        return List.of(new GenericStack(AEItemKey.of(Items.NETHER_WART), 3), chemical(MekanismChemicals.OXYGEN.asStack(1), 100));
    }

    private static long reconstructionEnergyPerTick() {
        return operationEnergy(BEInterstellarAntineutronicMatterReconstructionApparatus.BASE_ENERGY_PER_TICK + 25_000L, 1);
    }

    private static void setTemperature(BEAppliedPatternThermalMachine machine, double temperature) {
        var heat = machine.getHeatCapacitor();
        heat.setHeat(temperature * heat.getHeatCapacity());
    }

    static AEFluidKey fluidKey(String id) {
        return AEFluidKey.of(BuiltInRegistries.FLUID.get(ResourceLocation.parse(id)));
    }

    private static void runProcessorOrder(GameTestHelper test, Block block, List<GenericStack> inputs,
            List<GenericStack> outputs, Consumer<BEAppliedPatternMachine> enableProcessing) {
        runProcessorOrder(test, block, inputs, outputs, List.of(), enableProcessing);
    }

    static void runProcessorOrder(GameTestHelper test, Block block, List<GenericStack> inputs,
            List<GenericStack> declared, List<GenericStack> automatic, Consumer<BEAppliedPatternMachine> enableProcessing) {
        var outputs = Stream.concat(declared.stream(), automatic.stream()).toList();
        var machinePos = new BlockPos(2, 1, 2);
        var drivePos = machinePos.east();
        test.setBlock(machinePos, block);
        test.setBlock(drivePos, AEBlocks.DRIVE.block());
        test.setBlock(drivePos.east(), AEBlocks.CREATIVE_ENERGY_CELL.block());
        test.setBlock(drivePos.south(), AEBlocks.CRAFTING_STORAGE_64K.block());
        BEAppliedPatternMachine machine = test.getBlockEntity(machinePos);
        DriveBlockEntity drive = test.getBlockEntity(drivePos);
        var cells = drive.getInternalInventory();
        cells.setItemDirect(0, AEItems.ITEM_CELL_1K.stack());
        cells.setItemDirect(1, cell("appflux:fe_256m_cell"));
        cells.setItemDirect(2, AEItems.FLUID_CELL_1K.stack());
        cells.setItemDirect(3, cell("appmek:chemical_storage_cell_1k"));
        if (block == PatternMachines.PATTERN_PROCESSORS.get(Kind.MATTER_RECONSTRUCTION).getBlock()) {
            cells.setItemDirect(9, cell("appflux:fe_256m_cell"));
        }
        var radioactive = Stream.concat(inputs.stream(), outputs.stream()).map(GenericStack::what).distinct()
                .filter(key -> key instanceof MekanismKey chemical && chemical.getStack().has(Radiation.class)).toList();
        for (int slot = 0; slot < radioactive.size(); slot++) {
            var key = (MekanismKey) radioactive.get(slot);
            // The default MEGA Cells configuration does not accept spent waste.
            var cell = key.getStack().is(MekanismChemicals.SPENT_NUCLEAR_WASTE)
                    ? AMEItems.BULK_CHEMICAL_CELL.asItem().getDefaultInstance() : cell("megacells:radioactive_chemical_cell");
            ((ICellWorkbenchItem) cell.getItem()).getConfigInventory(cell).setStack(0, new GenericStack(key, 1));
            cells.setItemDirect(4 + slot, cell);
        }

        var mainProduct = outputs.getFirst();
        var registries = test.getLevel().registryAccess();
        var pattern = PatternDetailsHelper.encodeProcessingPattern(inputs, declared);
        var wrongOutputs = new ArrayList<>(declared);
        wrongOutputs.set(0, new GenericStack(mainProduct.what(), mainProduct.amount() + 1));
        var wrongRatio = PatternDetailsHelper.encodeProcessingPattern(inputs, wrongOutputs);
        var plan = new AtomicReference<Future<ICraftingPlan>>();
        var player = test.makeMockPlayer(GameType.SURVIVAL);
        var source = IActionSource.ofPlayer(player);
        var requester = new ICraftingSimulationRequester() {
            @Override
            public IActionSource getActionSource() {
                return source;
            }

            @Override
            public IGridNode getGridNode() {
                return machine.getMainNode().getNode();
            }
        };

        var sequence = test.startSequence()
                .thenWaitUntil(() -> test.assertTrue(machine.getMainNode().isActive(), "ME grid not ready"))
                .thenWaitUntil(() -> test.assertTrue(!machine.getGrid().getCraftingService().getCpus().isEmpty(), "Crafting CPU not ready"))
                .thenExecute(() -> {
                    if (machine instanceof BEAppliedPatternThermalMachine thermal) {
                        setTemperature(thermal, HeatAPI.AMBIENT_TEMP);
                    }
                    test.assertTrue(!machine.installPattern(wrongRatio), "The machine accepted a wrong output ratio");
                    test.assertTrue(machine.installPattern(pattern), "The machine rejected its recipe");
                    var counters = new KeyCounter();
                    inputs.forEach(input -> counters.add(input.what(), input.amount()));
                    test.assertTrue(machine.pushPattern(machine.getAvailablePatterns().getFirst(), new KeyCounter[]{counters}),
                            "Initial batch rejected");
                    machine.loadWithComponents(machine.saveWithoutMetadata(registries), registries);
                    test.assertValueEqual(machine.cancelPendingCrafts().batches(), 1, "Restored batch canceled");
                    test.assertValueEqual(machine.cancelPendingCrafts().batches(), 0, "Repeated cancellation");
                })
                .thenWaitUntil(() -> {
                    inputs.forEach(input -> assertStored(test, machine, input.what(), input.amount()));
                    for (var output : outputs) {
                        if (inputs.stream().noneMatch(input -> input.what().equals(output.what()))) {
                            assertStored(test, machine, output.what(), 0);
                        }
                    }
                })
                .thenExecute(() -> {
                    var crafting = machine.getGrid().getCraftingService();
                    test.assertTrue(crafting.isCraftable(mainProduct.what()), "Pattern missing from the ME grid");
                    plan.set(crafting.beginCraftingCalculation(test.getLevel(), requester, mainProduct.what(), mainProduct.amount(),
                            CalculationStrategy.REPORT_MISSING_ITEMS));
                })
                .thenWaitUntil(() -> test.assertTrue(plan.get().isDone(), "Waiting for the ME crafting plan"))
                .thenExecute(() -> {
                    var request = plan.get().resultNow();
                    test.assertTrue(!request.simulation(), "Plan missing inputs: " + request.missingItems().keySet());
                    var result = machine.getGrid().getCraftingService().submitJob(request, null, null, true, source);
                    test.assertTrue(result.successful(), "Crafting submission failed: " + result.errorCode());
                });
        if (enableProcessing != null) {
            sequence.thenWaitUntil(() -> {
                        var pending = machine.saveWithoutMetadata(registries).getList("pending_craft", Tag.TAG_COMPOUND);
                        test.assertValueEqual(pending.size(), 1, "CPU dispatched one batch while the machine could not process it");
                    })
                    .thenExecute(() -> {
                        outputs.forEach(output -> assertStored(test, machine, output.what(), 0));
                        machine.loadWithComponents(machine.saveWithoutMetadata(registries), registries);
                        enableProcessing.accept(machine);
                    });
        }
        sequence.thenWaitUntil(() -> {
                    outputs.forEach(output -> assertStored(test, machine, output.what(), output.amount()));
                    for (var input : inputs) {
                        if (outputs.stream().noneMatch(output -> output.what().equals(input.what()))) {
                            assertStored(test, machine, input.what(), 0);
                        }
                    }
                })
                .thenSucceed();
    }

    private static void runOrder(GameTestHelper test, Block block, List<GenericStack> inputs, List<GenericStack> outputs,
            long energyUsage, int duration) {
        BlockPos machinePos = new BlockPos(2, 1, 2);
        BlockPos drivePos = machinePos.east();
        test.setBlock(machinePos, block);
        test.setBlock(drivePos, AEBlocks.DRIVE.block());
        test.setBlock(drivePos.east(), AEBlocks.CREATIVE_ENERGY_CELL.block());
        test.setBlock(drivePos.south(), AEBlocks.CRAFTING_STORAGE_1K.block());
        BEAppliedPatternMachine machine = test.getBlockEntity(machinePos);
        DriveBlockEntity drive = test.getBlockEntity(drivePos);
        drive.getInternalInventory().setItemDirect(0, AEItems.ITEM_CELL_1K.stack());
        drive.getInternalInventory().setItemDirect(1, cell("appflux:fe_1k_cell"));
        drive.getInternalInventory().setItemDirect(2, AEItems.FLUID_CELL_1K.stack());
        drive.getInternalInventory().setItemDirect(3, cell("appmek:chemical_storage_cell_1k"));

        var output = outputs.getFirst();
        var pattern = PatternDetailsHelper.encodeProcessingPattern(inputs, outputs);
        var wrongOutputs = new ArrayList<>(outputs);
        wrongOutputs.set(0, new GenericStack(output.what(), output.amount() + 1));
        var wrongRatio = PatternDetailsHelper.encodeProcessingPattern(inputs, wrongOutputs);
        long fePerOperation = operationEnergy(energyUsage, duration);
        long firstHalf = output.amount() / 2;
        var plan = new AtomicReference<Future<ICraftingPlan>>();
        var player = test.makeMockPlayer(GameType.SURVIVAL);
        var playerSource = IActionSource.ofPlayer(player);
        var requester = new ICraftingSimulationRequester() {
            @Override
            public IActionSource getActionSource() {
                return playerSource;
            }

            @Override
            public IGridNode getGridNode() {
                return machine.getMainNode().getNode();
            }
        };

        test.startSequence()
                .thenWaitUntil(() -> test.assertTrue(machine.getMainNode().isActive(), "ME grid not ready"))
                .thenWaitUntil(() -> test.assertTrue(!machine.getMainNode().getGrid().getCraftingService().getCpus()
                        .isEmpty(), "Crafting CPU not ready"))
                .thenExecute(() -> {
                    test.assertTrue(!machine.installPattern(wrongRatio), "A pattern with the wrong ratio was accepted");
                    if (outputs.size() > 1) {
                        var missingByproduct = PatternDetailsHelper.encodeProcessingPattern(inputs, List.of(output));
                        test.assertTrue(!machine.installPattern(missingByproduct), "A pattern missing a byproduct was accepted");
                    }
                    player.setItemInHand(InteractionHand.MAIN_HAND, pattern);
                    test.useBlock(machinePos, player);
                    test.assertTrue(pattern.isEmpty(), "Right-click did not install the pattern");
                    for (var input : inputs) {
                        long stock = input.amount() * 8;
                        test.assertValueEqual(machine.getMeStorage().insert(input.what(), stock, Actionable.MODULATE, SOURCE),
                                stock, "Stock " + input.what());
                    }
                })
                .thenExecuteAfter(5, () -> {
                    inputs.forEach(input -> assertStored(test, machine, input.what(), input.amount() * 8));
                    outputs.forEach(produced -> assertStored(test, machine, produced.what(), 0));
                    var crafting = machine.getMainNode().getGrid().getCraftingService();
                    test.assertTrue(crafting.isCraftable(output.what()), "Pattern is missing from the ME grid");
                    plan.set(crafting.beginCraftingCalculation(test.getLevel(), requester, output.what(), output.amount(),
                            CalculationStrategy.REPORT_MISSING_ITEMS));
                })
                .thenWaitUntil(() -> test.assertTrue(plan.get().isDone(), "Waiting for ME crafting plan"))
                .thenExecute(() -> {
                    var crafting = machine.getMainNode().getGrid().getCraftingService();
                    var calculatedPlan = plan.get().resultNow();
                    test.assertTrue(!calculatedPlan.simulation(), "Plan missing inputs: " + calculatedPlan.missingItems().keySet());
                    var result = crafting.submitJob(calculatedPlan, null, null, true, playerSource);
                    test.assertTrue(result.successful(), "Crafting submission failed: " + result.errorCode());
                })
                .thenWaitUntil(() -> test.assertValueEqual(
                        machine.getMainNode().getGrid().getCraftingService().getRequestedAmount(output.what()),
                        output.amount(), "CPU waiting for output while the machine has no FE"))
                .thenExecuteAfter(5, () -> {
                    inputs.forEach(input -> assertStored(test, machine, input.what(), input.amount() * 7));
                    assertStored(test, machine, output.what(), 0);
                    supplyEnergy(test, machine, fePerOperation * firstHalf);
                })
                .thenWaitUntil(() -> test.assertValueEqual(
                        machine.getMainNode().getGrid().getCraftingService().getRequestedAmount(output.what()),
                        output.amount() - firstHalf, "CPU received the first half of the order"))
                .thenExecute(() -> supplyEnergy(test, machine, fePerOperation * (output.amount() - firstHalf + 1)))
                .thenWaitUntil(() -> assertStored(test, machine, output.what(), output.amount()))
                .thenExecuteAfter(5, () -> {
                    inputs.forEach(input -> assertStored(test, machine, input.what(), input.amount() * 7));
                    outputs.forEach(produced -> assertStored(test, machine, produced.what(), produced.amount()));
                    assertStored(test, machine, machine.feKey, fePerOperation);
                })
                .thenSucceed();
    }

    static ItemStack cell(String id) {
        return BuiltInRegistries.ITEM.getOptional(ResourceLocation.parse(id)).orElseThrow().getDefaultInstance();
    }

    static long operationEnergy(long energyUsage, int duration) {
        return Math.max(1, IEnergyConversionHelper.INSTANCE.feConversion()
                .convertTo(MathUtils.multiplyClamped(energyUsage, duration)));
    }

    static void supplyEnergy(GameTestHelper test, BEAppliedPatternMachine machine, long amount) {
        test.assertValueEqual(machine.getMeStorage().insert(machine.feKey, amount, Actionable.MODULATE, SOURCE),
                amount, "Store FE");
    }

    static void assertStored(GameTestHelper test, BEAppliedPatternMachine machine, AEKey key, long amount) {
        test.assertValueEqual(machine.getMeStorage().extract(key, Long.MAX_VALUE, Actionable.SIMULATE, SOURCE),
                amount, "Stored " + key);
    }
}
