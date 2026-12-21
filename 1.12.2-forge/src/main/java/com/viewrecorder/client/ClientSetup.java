package com.viewrecorder.client;

/** Client-only startup: key binding plus the shutdown drain for the writer. */
public final class ClientSetup {

    public static void init() {
        ClientKeys.register();
        Runtime.getRuntime().addShutdownHook(
                new Thread(RecordingController::shutdown, "viewrecorder-shutdown"));
    }

    private ClientSetup() {
    }
}
