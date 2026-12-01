package com.randomlunacy.quarrycraft2.quarry;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.file.Files;

import com.randomlunacy.quarrycraft2.QuarryCraft2;
import com.randomlunacy.quarrycraft2.objects.Quarries;
import com.randomlunacy.quarrycraft2.objects.Quarry;

import org.bukkit.World;
import org.bukkit.block.Chest;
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
}
