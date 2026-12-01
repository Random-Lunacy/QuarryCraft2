package com.randomlunacy.quarrycraft2.objects;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.randomlunacy.quarrycraft2.QuarryCraft2;
import com.randomlunacy.quarrycraft2.utils.Logger;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Chest;
import org.bukkit.entity.Player;

public class Quarries
{
    private static final String QUARRIES_FILE_NAME = "quarries.txt";
    private List<Quarry> myQuarries;

    public Quarries()
    {
        myQuarries = new ArrayList<>();
        loadQuarries();
    }

    public List<Quarry> getQuarries()
    {
        return myQuarries;
    }

    public Quarry getQuarry(Chest centreChest)
    {
        for (Quarry quarry : myQuarries)
        {
            if (quarry.isSameCentreChest(centreChest))
                return quarry;
        }
        return null;
    }

    public void removeQuarry(Quarry q)
    {
        int i = findQuarryIndex(q);
        if (i != -1)
        {
            myQuarries.get(i).cancel();
            myQuarries.get(i).releaseResources();
            myQuarries.remove(i);
            saveQuarries();
        }
    }

    private int findQuarryIndex(Quarry q)
    {
        for (int i = 0; i < myQuarries.size(); i++)
        {
            if (q.getLocation().equals(myQuarries.get(i).getLocation()))
            {
                return i;
            }
        }
        // Quarry not found
        return -1;
    }

    // Check if the file exists and is not a directory
    private static boolean isFileExists(File file)
    {
        return file.exists() && !file.isDirectory();
    }

    /** The quarries file for a world, in the plugin's data folder: independent of the server's world folder layout. */
    private static File quarriesFile(World w)
    {
        String safeName = w.getName().replaceAll("[^A-Za-z0-9._-]", "_");
        return new File(new File(QuarryCraft2.getInstance().getDataFolder(), "quarries"), safeName + ".txt");
    }

    public void saveQuarries()
    {
        for (World w : Bukkit.getWorlds())
        {
            String wName = w.getName();
            File quarryFile = quarriesFile(w);
            String path = quarryFile.getPath();
            String fileString = "";
            for (Quarry q : myQuarries)
            {
                Location quarryLoc = q.getLocation();
                if (!quarryLoc.getWorld().getName().equals(wName))
                    continue;
                int minX = q.getMinX();
                int minZ = q.getMinZ();
                int maxX = q.getMaxX();
                int maxZ = q.getMaxZ();
                fileString += quarryLoc.getWorld().getName() + ";" + quarryLoc.getBlockX() + ";" + quarryLoc.getBlockY() + ";"
                        + quarryLoc.getBlockZ() + ";" + minX + ";" + minZ + ";" + maxX + ";" + maxZ + ";" + q.isClassicMode()
                        + ";" + q.getOwner() + ";" + q.isPaused() + ";" + q.getStoredEnergy() + "\n";
            }

            try
            {
                Files.createDirectories(quarryFile.getParentFile().toPath());
                // Write beside the file and move it into place, so a failed write never loses the old file
                Path temp = Files.createTempFile(quarryFile.getParentFile().toPath(), "quarries", ".tmp");
                Files.write(temp, fileString.getBytes(StandardCharsets.UTF_8));
                Files.move(temp, quarryFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
            catch (IOException e)
            {
                Logger.logSevere("Failure writing to '" + path + "': " + e);
            }
        }

    }

    private void loadQuarries()
    {
        for (World w : Bukkit.getWorlds())
        {
            String path = quarriesFile(w).getPath();

            if (!isFileExists(new File(path)))
            {
                // Nothing saved for this world yet
                saveQuarries();
                continue;
            }
            try
            {
                BufferedReader inFile = new BufferedReader(new FileReader(path));
                String currentCoords;
                String[] locString;
                int minX;
                int minZ;
                int maxX;
                int maxZ;
                boolean classicMode;
                int x;
                int y;
                int z;
                UUID ownerId;
                do
                {
                    currentCoords = inFile.readLine();
                    if (currentCoords == null)
                        break;
                    locString = currentCoords.split(";");
                    x = Integer.parseInt(locString[1]);
                    y = Integer.parseInt(locString[2]);
                    z = Integer.parseInt(locString[3]);
                    minX = Integer.parseInt(locString[4]);
                    minZ = Integer.parseInt(locString[5]);
                    maxX = Integer.parseInt(locString[6]);
                    maxZ = Integer.parseInt(locString[7]);
                    try
                    {
                        ownerId = UUID.fromString(locString[9].trim());
                    }
                    catch (IllegalArgumentException e)
                    {
                        Logger.logSevere("Skipping quarry at " + locString[0] + " " + x + "," + y + "," + z
                                + ": owner '" + locString[9].trim() + "' is not a UUID");
                        continue;
                    }
                    boolean isPaused = false;
                    if (locString.length >= 11)
                        isPaused = locString[10].trim().equals("true");
                    float storedEnergy = 0f;
                    if (locString.length >= 12)
                    {
                        try
                        {
                            storedEnergy = Float.parseFloat(locString[11].trim());
                        }
                        catch (NumberFormatException e)
                        {
                            Logger.logSevere("Ignoring unreadable stored energy '" + locString[11].trim() + "' for quarry at "
                                    + locString[0] + " " + x + "," + y + "," + z);
                        }
                    }
                    classicMode = locString[8].trim().contentEquals("true");
                    Location quarryLoc = new Location(Bukkit.getWorld(locString[0]), x, y, z);
                    addQuarry(quarryLoc, minX, maxX, minZ, maxZ, classicMode, ownerId, isPaused, storedEnergy);

                }
                while (currentCoords != null);
                inFile.close();
            }
            catch (IOException e)
            {
                Logger.logSevere("Failure reading from '" + path + "': " + e);
            }
        }
    }

    public boolean addQuarry(Chest centreChest, UUID owner)
    {
        if (getQuarry(centreChest) == null)
        {
            Quarry quarry = new Quarry(centreChest, owner);
            if (quarryIntersects(quarry))
                return false;
            myQuarries.add(quarry);
            quarry.runTaskTimer(QuarryCraft2.getInstance(), 0, 0);
            return true;
        }
        return false;
    }

    public boolean addQuarry(Location centreChestLocation, int minX, int maxX, int minZ, int maxZ, boolean mode, UUID owner,
            boolean paused)
    {
        return addQuarry(centreChestLocation, minX, maxX, minZ, maxZ, mode, owner, paused, 0f);
    }

    public boolean addQuarry(Location centreChestLocation, int minX, int maxX, int minZ, int maxZ, boolean mode, UUID owner,
            boolean paused, float storedEnergy)
    {
        if (centreChestLocation.getWorld().getBlockAt(centreChestLocation).getType().equals(Material.CHEST))
        {
            Quarry quarry = new Quarry((Chest) centreChestLocation.getWorld().getBlockAt(centreChestLocation).getState(), minX,
                    maxX, minZ, maxZ, mode, owner);
            if (quarryIntersects(quarry))
            {
                return false;
            }
            quarry.setPaused(paused);
            quarry.setStoredEnergy(storedEnergy);
            myQuarries.add(quarry);
            quarry.runTaskTimer(QuarryCraft2.getInstance(), 0, 0);
            return true;
        }
        return false;
    }

    public int countQuarries(Player p)
    {
        int count = 0;
        for (Quarry q : myQuarries)
            if (q.isOwner(p))
                count++;
        return count;
    }

    private boolean quarryIntersects(Quarry qc)
    {
        for (Quarry q : myQuarries)
        {
            if (qc.getCentreChestLocation().equals(q.getCentreChestLocation()))
                continue;
            if (q.ptIntersects(qc.getWorld(), qc.getMinX(), qc.getMinZ())
                    || q.ptIntersects(qc.getWorld(), qc.getMinX(), qc.getMaxZ())
                    || q.ptIntersects(qc.getWorld(), qc.getMaxX(), qc.getMinZ())
                    || q.ptIntersects(qc.getWorld(), qc.getMaxX(), qc.getMaxZ())
                    || qc.ptIntersects(q.getWorld(), q.getMinX(), q.getMinZ())
                    || qc.ptIntersects(q.getWorld(), q.getMinX(), q.getMaxZ())
                    || qc.ptIntersects(q.getWorld(), q.getMaxX(), q.getMinZ())
                    || qc.ptIntersects(q.getWorld(), q.getMaxX(), q.getMaxZ()))
                return true;
        }
        return false;
    }

    public boolean canInteract(Location l, Player p)
    {
        for (Quarry q : myQuarries)
            if (!q.canInteractAt(l, p))
                return false;
        return true;
    }

    public boolean canBreak(Location l, Player p)
    {
        for (Quarry q : myQuarries)
            if (!q.canBreak(l, p))
                return false;
        return true;
    }

    public boolean pistonAllowed(World w, int x, int y, int z)
    {
        for (Quarry q : myQuarries)
        {
            if (q.isPistonNearby(w, x, y, z))
                return false;
        }
        return true;
    }
}
