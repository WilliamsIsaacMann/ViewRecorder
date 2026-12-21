package com.viewrecorder;

import net.minecraftforge.fml.common.Mod;

/**
 * Entry point for View Recorder, a client-side view recorder.
 *
 * <p>All behavior lives behind client-only event subscribers and a client mixin
 * config, so a dedicated server never loads the recording classes.</p>
 */
@Mod(Constants.MODID)
public final class ViewRecorderMod {
}
