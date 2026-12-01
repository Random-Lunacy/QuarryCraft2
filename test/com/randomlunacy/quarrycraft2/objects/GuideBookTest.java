package com.randomlunacy.quarrycraft2.objects;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import com.randomlunacy.quarrycraft2.QuarryCraft2;
import com.randomlunacy.quarrycraft2.guide.BookPage;
import com.randomlunacy.quarrycraft2.guide.GuideDocument;
import com.randomlunacy.quarrycraft2.guide.GuideMarkdown;
import com.randomlunacy.quarrycraft2.guide.GuidePaginator;


import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.inventory.ItemStack;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockbukkit.mockbukkit.MockBukkit;
import org.mockbukkit.mockbukkit.ServerMock;
import org.mockbukkit.mockbukkit.entity.PlayerMock;

/** MockBukkit does not implement book pages, so the book item is replaced and the pages it would get are captured. */
class GuideBookTest
{
    private ServerMock server;
    private QuarryCraft2 plugin;
    private PlayerMock player;
    private List<BookPage> lastPages;
    private int builds;

    @BeforeEach
    void setUp()
    {
        server = MockBukkit.mock();
        plugin = MockBukkit.load(QuarryCraft2.class);
        player = server.addPlayer("Reader");
        while (player.nextMessage() != null)
        {
            // drop the welcome messages
        }
        lastPages = null;
        builds = 0;
    }

    @AfterEach
    void tearDown()
    {
        MockBukkit.unmock();
    }

    private GuideBook guideBook(Supplier<String> source)
    {
        return new GuideBook(source, () -> false)
        {
            @Override
            ItemStack buildBook(List<BookPage> pages)
            {
                lastPages = new ArrayList<>(pages);
                builds++;
                return new ItemStack(Material.WRITTEN_BOOK);
            }
        };
    }

    private static String plain(String message)
    {
        return ChatColor.stripColor(message);
    }

    private boolean hasBook()
    {
        for (ItemStack item : player.getInventory().getContents())
            if (item != null && item.getType() == Material.WRITTEN_BOOK)
                return true;
        return false;
    }

    @Test
    void theBookGetsThePagesThePaginatorPlanned()
    {
        String md = "# T\n## A\nhello\n## B\nworld\n";
        guideBook(() -> md).giveGuideBook(player);
        GuideDocument doc = GuideMarkdown.parse(md);
        assertEquals(GuidePaginator.paginate(doc).totalPages(), lastPages.size());
        assertTrue(hasBook());
    }

    @Test
    void theShippedGuideBuildsAFullBook()
    {
        GuideBook guide = new GuideBook()
        {
            @Override
            ItemStack buildBook(List<BookPage> pages)
            {
                lastPages = new ArrayList<>(pages);
                return new ItemStack(Material.WRITTEN_BOOK);
            }
        };
        guide.giveGuideBook(player);
        assertNotNull(lastPages);
        assertTrue(lastPages.size() > 6, "title, contents and several sections: " + lastPages.size());
    }

    @Test
    void aMissingGuideTellsThePlayerAndGivesNoBook()
    {
        guideBook(() -> null).giveGuideBook(player);
        assertEquals(plain(Messages.getGuideUnavailable()), plain(player.nextMessage()));
        assertNull(lastPages);
        assertTrue(!hasBook());
    }

    @Test
    void anEmptyGuideIsTreatedAsMissing()
    {
        guideBook(() -> "  \n").giveGuideBook(player);
        assertEquals(plain(Messages.getGuideUnavailable()), plain(player.nextMessage()));
    }

    @Test
    void theGuideIsReadOnceAndReusedForEveryPlayer()
    {
        int[] reads = {0};
        GuideBook guide = guideBook(() ->
        {
            reads[0]++;
            return "# T\n## A\nhello\n";
        });
        guide.giveGuideBook(player);
        guide.giveGuideBook(server.addPlayer("Second"));
        assertEquals(2, builds);
        assertEquals(1, reads[0]);
    }

    @Test
    void theGuideIconsOptionTurnsIconsOffEvenOnPaper() throws java.io.IOException
    {
        assertTrue(GuideBook.iconsEnabled(), "the test server is Paper and the option defaults to on");
        java.nio.file.Path file = new java.io.File(plugin.getDataFolder(), "config.yml").toPath();
        java.nio.file.Files.writeString(file, java.nio.file.Files.readString(file) + "\nguide-icons: false\n");
        QuarryCraft2.getInstance().getMainConfig().reload();
        assertTrue(!GuideBook.iconsEnabled());
    }

    @Test
    void aSecondRequestInsideTheCooldownIsRefused()
    {
        GuideBook guide = guideBook(() -> "# T\n## A\nhello\n");
        guide.giveGuideBook(player);
        guide.giveGuideBook(player);
        assertEquals(1, builds);
        String refusal = player.nextMessage();
        assertNotNull(refusal);
        assertTrue(refusal.contains("Please wait"));
    }
}
