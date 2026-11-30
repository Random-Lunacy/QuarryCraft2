package com.randomlunacy.quarrycraft2.quarry;

import java.util.function.Supplier;

import com.randomlunacy.quarrycraft2.objects.QuarryFuel;

import org.bukkit.Material;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;

/**
 * A quarry's fuel: energy left over from earlier burning plus the fuel items in its centre chest. Burning an item gives its
 * whole energy value, so any part not used is kept as stored energy.
 */
public final class QuarryFuelStore
{
    private float storedEnergy;

    public float getStoredEnergy()
    {
        return storedEnergy;
    }

    public void setStoredEnergy(float storedEnergy)
    {
        this.storedEnergy = storedEnergy;
    }

    /**
     * @param chest looked up only if the stored energy is not enough on its own
     * @return true if stored energy plus the fuel in the chest covers {@code amount}
     */
    public boolean hasFuel(Supplier<Inventory> chest, float amount)
    {
        float energySoFar = storedEnergy;
        if (energySoFar >= amount)
        {
            return true;
        }
        Inventory centreInv = chest.get();
        QuarryFuel currentFuel;
        for (int i = 0; i < centreInv.getSize(); i++)
        {
            ItemStack currentItem = centreInv.getItem(i);
            if (currentItem == null)
                continue;
            currentFuel = QuarryFuel.getFuel(currentItem.getType());
            if (currentFuel != null)
                energySoFar += currentFuel.getEnergyValue() * centreInv.getItem(i).getAmount();
            if (energySoFar >= amount)
            {
                return true;
            }
        }
        return false;
    }

    /**
     * Pays {@code amount} of energy: stored energy first, then the fuel items in slot order, keeping what is left of the last
     * item as stored energy.
     *
     * @return false (taking nothing) if there is not enough fuel
     */
    public boolean consume(Supplier<Inventory> chest, float amount)
    {
        float energyToConsume = amount;
        float tempStoredEnergy = storedEnergy;
        if (storedEnergy > 0)
        {
            if (storedEnergy >= energyToConsume)
            {
                storedEnergy -= energyToConsume;
                return true;
            }
            else
            {
                energyToConsume -= tempStoredEnergy;
                tempStoredEnergy = 0;
            }
        }
        if (hasFuel(chest, energyToConsume))
        {
            Inventory centreInv = chest.get();
            QuarryFuel currentFuel;
            for (int i = 0; i < centreInv.getSize(); i++)
            {
                ItemStack currentItem = centreInv.getItem(i);
                if (currentItem != null)
                    currentFuel = QuarryFuel.getFuel(centreInv.getItem(i).getType());
                else
                    currentFuel = null;

                if (currentFuel != null)
                {

                    float stackEnergy = currentFuel.getEnergyValue() * centreInv.getItem(i).getAmount();

                    if (stackEnergy <= energyToConsume)
                    {
                        // Take the whole stack
                        if (centreInv.getItem(i).getType() != Material.NETHER_STAR)
                            centreInv.setItem(i, new ItemStack(Material.AIR));

                        energyToConsume -= stackEnergy;

                        if (energyToConsume == 0)
                        {
                            storedEnergy = tempStoredEnergy;
                            return true;
                        }
                    }
                    else
                    {
                        // Take part of the stack
                        int numToTake = (int) Math.ceil(energyToConsume / currentFuel.getEnergyValue());
                        centreInv.getItem(i).setAmount(centreInv.getItem(i).getAmount() - numToTake);
                        tempStoredEnergy += numToTake * currentFuel.getEnergyValue();
                        tempStoredEnergy -= energyToConsume;
                        storedEnergy = tempStoredEnergy;

                        return true;
                    }

                }
            }

            // This should never happen
            return false;
        }
        else
        {
            return false;
        }
    }
}
