package com.vehicle;

import com.google.gson.Gson;
import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;
import javax.inject.Inject;
import javax.swing.JDialog;
import javax.swing.JOptionPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.client.config.ConfigManager;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.OkHttpClient;
import okhttp3.Response;

@Slf4j
final class VehicleUpdates {
    private static final String SNOOZE_UNTIL = "nextUpdateCheck";
    private static final String UPDATE = "Update on exit";
    private static final String LATER = "Remind me later";

    @Inject
    private OkHttpClient http;

    @Inject
    private Gson gson;

    @Inject
    private Client client;

    @Inject
    private ConfigManager config;

    // Accessed on the EDT. An obsolete request cannot reopen a dialog after shutdown.
    private Call check;
    private JDialog dialog;

    void setEnabled(boolean enabled) {
        SwingUtilities.invokeLater(() -> {
            if (check != null) {
                check.cancel();
                check = null;
            }
            if (dialog != null) {
                dialog.dispose();
                dialog = null;
            }
            String installed = System.getProperty(VehicleRelease.VERSION_PROPERTY);
            if (enabled && installed != null && !GraphicsEnvironment.isHeadless()) {
                checkForUpdate(installed);
            }
        });
    }

    private void checkForUpdate(String installed) {
        String local = System.getenv("LOCALAPPDATA");
        Long until = config.getConfiguration(VehicleConfig.GROUP, SNOOZE_UNTIL, Long.class);
        if (local == null || (until != null && until > System.currentTimeMillis())) {
            return;
        }
        Path setup = Path.of(local, "Vehicle", VehicleRelease.SETUP);
        if (!setup.isAbsolute() || !Files.isRegularFile(setup)) {
            return;
        }
        check = VehicleRelease.latest(http);
        check.enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException error) {
                log.debug("Vehicle update check unavailable", error);
            }

            @Override
            public void onResponse(Call call, Response response) {
                try (response) {
                    VehicleRelease release = VehicleRelease.newerRelease(response, gson, installed);
                    if (release != null) {
                        SwingUtilities.invokeLater(() -> {
                            if (call == check) {
                                offerUpdate(setup, installed, release);
                            }
                        });
                    }
                } catch (IOException | RuntimeException error) {
                    log.debug("Could not read the Vehicle release", error);
                }
            }
        });
    }

    private void offerUpdate(Path setup, String installed, VehicleRelease release) {
        // Never interpret release notes as Swing HTML or as command-line arguments.
        JTextArea notes = new JTextArea(release.notes(), 0, 35);
        notes.setEditable(false);
        notes.setOpaque(false);
        notes.setLineWrap(true);
        notes.setWrapStyleWord(true);
        Object[] content = {
                "Vehicle v" + installed + "  \u2192  " + release.tag(), notes,
                "Setup will verify the download and update Vehicle after you exit RuneLite."
        };
        JOptionPane prompt = new JOptionPane(content, JOptionPane.INFORMATION_MESSAGE,
                JOptionPane.DEFAULT_OPTION, null, new Object[]{UPDATE, LATER}, LATER);
        JDialog offer = notice(prompt, "Vehicle update available");
        prompt.addPropertyChangeListener(JOptionPane.VALUE_PROPERTY, event -> {
            if (dialog != offer || prompt.getValue() == JOptionPane.UNINITIALIZED_VALUE) {
                return;
            }
            dialog.dispose();
            dialog = null;
            if (UPDATE.equals(event.getNewValue())) {
                try {
                    updater(setup, release.tag()).start();
                } catch (IOException | SecurityException error) {
                    log.warn("Could not start Vehicle Setup", error);
                    dialog = notice(new JOptionPane("Close RuneLite and run the latest installer manually.",
                            JOptionPane.WARNING_MESSAGE), "Could not open Vehicle Setup");
                    dialog.setVisible(true);
                }
            } else {
                config.setConfiguration(VehicleConfig.GROUP, SNOOZE_UNTIL,
                        System.currentTimeMillis() + TimeUnit.DAYS.toMillis(1));
            }
        });
        dialog = offer;
        offer.setVisible(true);
    }

    private JDialog notice(JOptionPane prompt, String title) {
        JDialog window = prompt.createDialog(client.getCanvas(), title);
        window.setModal(false);
        window.setAutoRequestFocus(false);
        return window;
    }

    static ProcessBuilder updater(Path setup, String tag) {
        ProcessBuilder builder = new ProcessBuilder(setup.toString(), "--update-on-exit",
                Long.toString(ProcessHandle.current().pid()), tag);
        builder.directory(setup.getParent().toFile());
        // The game process can carry login material. Setup needs only basic Windows paths.
        builder.environment().clear();
        for (String name : new String[]{"SystemRoot", "WINDIR", "LOCALAPPDATA", "APPDATA", "USERPROFILE", "TEMP", "TMP"}) {
            String value = System.getenv(name);
            if (value != null) {
                builder.environment().put(name, value);
            }
        }
        return builder;
    }
}
