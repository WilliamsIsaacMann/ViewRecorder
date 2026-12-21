package com.viewrecorder;

import com.viewrecorder.client.ClientSetup;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.relauncher.Side;

/**
 * Entry point for View Recorder on 1.12.2 Forge.
 *
 * <p>Client-only behavior: the key binding and the recording hook are only
 * registered when the physical side is the client.</p>
 */
@Mod(modid = Constants.MODID, name = Constants.NAME, version = Constants.VERSION,
        acceptableRemoteVersions = "*")
public final class ViewRecorderMod {

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        if (event.getSide() == Side.CLIENT) {
            ClientSetup.init();
        }
    }
}
