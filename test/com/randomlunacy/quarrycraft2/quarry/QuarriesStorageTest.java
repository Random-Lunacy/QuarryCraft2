package com.randomlunacy.quarrycraft2.quarry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.file.Files;

import com.randomlunacy.quarrycraft2.QuarryCraft2;
import com.randomlunacy.quarrycraft2.objects.Quarries;
import com.randomlunacy.quarrycraft2.objects.Quarry;

import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Chest;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** Where quarries are saved: the plugin's data folder, whatever the server's world folder layout (#117, #73). */
class QuarriesStorageTest
{
    private ServerMock server;
    private World world;
    private PlayerMock owner;

    @BeforeEach
    void setUp()
    {
        server = MockBukkit.mock();
        MockBukkit.load(QuarryCraft2.class);
        world = server.addSimpleWorld("world_nether");
        owner = server.addPlayer("Owner");
        // The mock server does not fire WorldLoadEvent for worlds added here
        QuarryCraft2.getInstance().getQuarryList().loadWorld(world);
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private File file()
    {
        return new File(new File(QuarryCraft2.getInstance().getDataFolder(), "quarries"), "world_nether.txt");
    }

    @Test
    void savesIntoThePluginDataFolderWhateverTheWorldFolderLayout() throws Exception
    {
        Chest chest = QuarryFixtures.buildLayout(world, 0, 100, 0, 0, 0, 0, 0);
        QuarryCraft2.getInstance().getQuarryList().addQuarry(chest, owner.getUniqueId());
        QuarryCraft2.getInstance().getQuarryList().saveQuarries();

        assertTrue(file().isFile(), "saved to " + file());
        assertTrue(Files.readString(file().toPath()).startsWith("world_nether;0;100;0;"));
        assertEquals(1, file().getParentFile().listFiles().length, "no temp file left behind");
    }

    @Test
    void unusedFuelEnergyAndPausedStateSurviveASaveAndReload() throws Exception
    {
        Chest chest = QuarryFixtures.buildLayout(world, 0, 100, 0, 0, 0, 0, 0);
        Quarries list = QuarryCraft2.getInstance().getQuarryList();
        list.addQuarry(chest, owner.getUniqueId());
        Quarry q = list.getQuarry(chest);
        q.setStoredEnergy(123.5f);
        q.setPaused(true);
        list.saveQuarries();
        list.getQuarries().forEach(Quarry::cancel);

        Quarries reloaded = new Quarries();
        Quarry again = reloaded.getQuarries().get(0);
        assertEquals(123.5f, again.getStoredEnergy(), 1e-4);
        assertTrue(again.isPaused());
        reloaded.getQuarries().forEach(Quarry::cancel);
    }

    @Test
    void linesWithoutAnEnergyColumnStillLoad() throws Exception
    {
        QuarryFixtures.buildLayout(world, 0, 100, 0, 0, 0, 0, 0);
        Files.createDirectories(file().getParentFile().toPath());
        Files.writeString(file().toPath(), "world_nether;0;100;0;-1;-1;1;1;true;" + owner.getUniqueId() + ";false\n");
        Quarries reloaded = new Quarries();
        assertEquals(1, reloaded.getQuarries().size());
        assertEquals(0f, reloaded.getQuarries().get(0).getStoredEnergy());
        reloaded.getQuarries().forEach(Quarry::cancel);
    }

    private void writeFileFor(String worldName, String owner) throws Exception
    {
        File f = new File(new File(QuarryCraft2.getInstance().getDataFolder(), "quarries"), worldName + ".txt");
        Files.createDirectories(f.getParentFile().toPath());
        Files.writeString(f.toPath(), worldName + ";0;100;0;-1;-1;1;1;true;" + owner + ";false;0.0\n");
    }

    @Test
    void aWorldLoadedAfterStartupHasItsQuarriesLoaded() throws Exception
    {
        World late = server.addSimpleWorld("late");
        QuarryFixtures.buildLayout(late, 0, 100, 0, 0, 0, 0, 0);
        writeFileFor("late", owner.getUniqueId().toString());
        Quarries list = QuarryCraft2.getInstance().getQuarryList();
        assertEquals(0, list.getQuarries().size());
        list.loadWorld(late);
        assertEquals(1, list.getQuarries().size());
        list.loadWorld(late);
        assertEquals(1, list.getQuarries().size(), "loading twice does not duplicate");
        list.getQuarries().forEach(Quarry::cancel);
    }

    @Test
    void aSaveBeforeAWorldIsLoadedDoesNotOverwriteItsFile() throws Exception
    {
        World late = server.addSimpleWorld("late2");
        writeFileFor("late2", owner.getUniqueId().toString());
        QuarryCraft2.getInstance().getQuarryList().saveQuarries();
        File f = new File(new File(QuarryCraft2.getInstance().getDataFolder(), "quarries"), "late2.txt");
        assertTrue(Files.readString(f.toPath()).startsWith("late2;0;100;0;"), "file kept for " + late.getName());
    }

    @Test
    void unloadingAWorldSavesAndStopsItsQuarriesAndTheFileIsReadAgainOnReload() throws Exception
    {
        Chest chest = QuarryFixtures.buildLayout(world, 0, 100, 0, 0, 0, 0, 0);
        Quarries list = QuarryCraft2.getInstance().getQuarryList();
        list.addQuarry(chest, owner.getUniqueId());
        list.unloadWorld(world);
        assertEquals(0, list.getQuarries().size());
        assertTrue(file().isFile());
        list.loadWorld(world);
        assertEquals(1, list.getQuarries().size());
        list.getQuarries().forEach(Quarry::cancel);
    }

    @Test
    void theWorldLoadEventLoadsTheQuarriesOnTheNextTick() throws Exception
    {
        World late = server.addSimpleWorld("late3");
        QuarryFixtures.buildLayout(late, 0, 100, 0, 0, 0, 0, 0);
        writeFileFor("late3", owner.getUniqueId().toString());
        Quarries list = QuarryCraft2.getInstance().getQuarryList();
        server.getPluginManager().callEvent(new org.bukkit.event.world.WorldLoadEvent(late));
        assertEquals(0, list.getQuarries().size(), "not until the next tick");
        server.getScheduler().performOneTick();
        assertEquals(1, list.getQuarries().size());
        list.getQuarries().forEach(Quarry::cancel);
    }

    @Test
    void theSavedFileHasTheSamePermissionsAsAnyNewFile() throws Exception
    {
        QuarryCraft2.getInstance().getQuarryList().saveQuarries();
        java.nio.file.Path plain = Files.createFile(file().toPath().resolveSibling("plain"));
        assertEquals(Files.getPosixFilePermissions(plain), Files.getPosixFilePermissions(file().toPath()));
    }

    @Test
    void sealingGlassIsRememberedAfterASaveAndReload() throws Exception
    {
        Chest chest = QuarryFixtures.buildLayout(world, 0, 100, 0, 0, 0, 0, 0);
        chest.getInventory().addItem(new ItemStack(Material.REDSTONE_BLOCK, 1));
        Quarries list = QuarryCraft2.getInstance().getQuarryList();
        list.addQuarry(chest, owner.getUniqueId());
        world.getBlockAt(-1, 98, -1).setType(Material.STONE);
        world.getBlockAt(0, 98, -1).setType(Material.WATER);
        list.getQuarry(chest).mineNextBlock();
        assertEquals(Material.GLASS, world.getBlockAt(0, 98, -1).getType(), "the water is sealed");
        list.saveQuarries();
        list.getQuarries().forEach(Quarry::cancel);

        world.getBlockAt(1, 98, -1).setType(Material.STONE);
        Quarries reloaded = new Quarries();
        Quarry again = reloaded.getQuarries().get(0);
        float before = again.getStoredEnergy();
        again.mineNextBlock();
        assertEquals(Material.AIR, world.getBlockAt(0, 98, -1).getType());
        assertEquals(Material.AIR, world.getBlockAt(1, 98, -1).getType(), "the glass was cleared on the way to the stone");
        assertEquals(before - Material.STONE.getHardness(), again.getStoredEnergy(), 1e-3, "only the stone is paid for");
        reloaded.getQuarries().forEach(Quarry::cancel);
    }
}
