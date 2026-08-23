package com.example.myapplication.bluetooth;

import android.Manifest;
import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothSocket;
import android.content.Context;
import android.content.pm.PackageManager;
import android.os.Build;

import androidx.core.content.ContextCompat;

import com.example.myapplication.data.GameEntity;
import com.example.myapplication.data.GameTypes;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

public class BLuetoothManager {
    public static final String ESP32_DEVICE_NAME = "ESP32_Simon_TFG";

    private static final Pattern SESSION_PACKET = Pattern.compile(
            "^(S,\\d+,\\d+,\\d+,\\d+,\\d+,-?\\d+,-?\\d+|T,\\d+,\\d+,\\d+,\\d+,\\d+)(\\|.*)?$");

    public interface OnGamePacketListener {
        void onPacket(GameEntity entity);

        void onConnected(String deviceName);

        void onDisconnected();

        void onError(String message);
    }

    private static final UUID SPP_UUID = UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");
    private final BluetoothAdapter bluetoothAdapter;
    private volatile boolean listening;

    public BLuetoothManager() {
        this.bluetoothAdapter = BluetoothAdapter.getDefaultAdapter();
    }

    public boolean isListening() {
        return listening;
    }

    public boolean hasBluetoothPermissions(Context context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            return ContextCompat.checkSelfPermission(context, Manifest.permission.BLUETOOTH_CONNECT)
                    == PackageManager.PERMISSION_GRANTED;
        }
        return true;
    }

    public boolean isBluetoothAvailableAndEnabled() {
        return bluetoothAdapter != null && bluetoothAdapter.isEnabled();
    }

    public BluetoothDevice findBondedEsp32() {
        if (bluetoothAdapter == null) {
            return null;
        }
        Set<BluetoothDevice> bonded = bluetoothAdapter.getBondedDevices();
        if (bonded == null) {
            return null;
        }
        for (BluetoothDevice device : bonded) {
            String name = device.getName();
            if (name != null && name.equals(ESP32_DEVICE_NAME)) {
                return device;
            }
        }
        for (BluetoothDevice device : bonded) {
            String name = device.getName();
            if (name != null && name.contains("ESP32")) {
                return device;
            }
        }
        return null;
    }

    public void connectAndListen(BluetoothDevice device, OnGamePacketListener listener) {
        if (listening) {
            listener.onError("Ya hay una conexion Bluetooth activa");
            return;
        }
        listening = true;
        new Thread(() -> {
            try (BluetoothSocket socket = device.createRfcommSocketToServiceRecord(SPP_UUID);
                 BufferedReader reader = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {
                socket.connect();
                String deviceName = device.getName() != null ? device.getName() : "ESP32";
                listener.onConnected(deviceName);
                String line;
                while (listening && (line = reader.readLine()) != null) {
                    line = line.trim();
                    if (line.isEmpty() || line.contains("[") || !SESSION_PACKET.matcher(line).matches()) {
                        continue;
                    }
                    GameEntity parsed = parsePacket(line);
                    if (parsed != null) {
                        listener.onPacket(parsed);
                    }
                }
            } catch (IOException ex) {
                listener.onError("Error Bluetooth: " + ex.getMessage());
            } finally {
                listening = false;
                listener.onDisconnected();
            }
        }).start();
    }

    public void disconnect() {
        listening = false;
    }

    /**
     * Simón (fin de partida):
     *   S,duracionMs,aciertos,fallos,nivelMax,completado,esperado,pulsado
     * Tarjetas (fin de partida):
     *   T,duracionMs,aciertos,fallos,intentos,completado
     */
    public GameEntity parsePacket(String packet) {
        if (packet == null) {
            return null;
        }
        String trimmed = packet.trim();
        if (trimmed.startsWith("S,")) {
            return parseSimonSession(trimmed.substring(2));
        }
        if (trimmed.startsWith("T,")) {
            return parseTarjetasSession(trimmed.substring(2));
        }
        return null;
    }

    private GameEntity parseSimonSession(String payload) {
        String base = payload;
        String detail = "";
        int pipe = payload.indexOf('|');
        if (pipe >= 0) {
            base = payload.substring(0, pipe);
            detail = payload.substring(pipe + 1);
        }
        String[] parts = base.split(",");
        if (parts.length != 7) {
            return null;
        }
        try {
            long durationMs = Long.parseLong(parts[0].trim());
            int hit = Integer.parseInt(parts[1].trim());
            int miss = Integer.parseInt(parts[2].trim());
            int level = Integer.parseInt(parts[3].trim());
            int completed = Integer.parseInt(parts[4].trim());
            int expected = Integer.parseInt(parts[5].trim());
            int pressed = Integer.parseInt(parts[6].trim());
            GameEntity entity = new GameEntity(durationMs, hit, miss, level, "esp32_bluetooth");
            entity.gameType = GameTypes.SIMON;
            entity.completed = completed;
            entity.expectedColor = expected;
            entity.pressedColor = pressed;
            entity.sessionDetail = detail;
            return entity;
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private GameEntity parseTarjetasSession(String payload) {
        String base = payload;
        String detail = "";
        int pipe = payload.indexOf('|');
        if (pipe >= 0) {
            base = payload.substring(0, pipe);
            detail = payload.substring(pipe + 1);
        }
        String[] parts = base.split(",");
        if (parts.length != 5) {
            return null;
        }
        try {
            long durationMs = Long.parseLong(parts[0].trim());
            int hits = Integer.parseInt(parts[1].trim());
            int misses = Integer.parseInt(parts[2].trim());
            int tries = Integer.parseInt(parts[3].trim());
            int completed = Integer.parseInt(parts[4].trim());
            GameEntity entity = new GameEntity(durationMs, hits, misses, tries, "esp32_bluetooth");
            entity.gameType = GameTypes.TARJETAS;
            entity.completed = completed;
            entity.sessionDetail = detail;
            return entity;
        } catch (NumberFormatException ex) {
            return null;
        }
    }
}
