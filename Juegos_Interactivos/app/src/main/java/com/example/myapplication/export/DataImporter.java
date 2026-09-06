package com.example.myapplication.export;

import android.content.Context;
import android.net.Uri;

import com.example.myapplication.data.AppDatabase;
import com.example.myapplication.data.GameEntity;
import com.example.myapplication.data.GameTypes;
import com.example.myapplication.data.UserEntity;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Restaura cuentas, usuarios y partidas desde los CSV exportados por {@link DataExporter}.
 * El PDF no se puede importar (es solo un informe visual).
 */
public final class DataImporter {

    /** Solo se usa si el CSV antiguo no trae contraseña. */
    public static final String DEFAULT_IMPORT_PASSWORD = "importado";

    public static final class Result {
        public int usersCreated;
        public int usersUpdated;
        public int gamesImported;
        public int rowsSkipped;
        public String message;
    }

    private static final SimpleDateFormat DISPLAY_DATE =
            new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());
    private static final String[] COLOR_NAMES = {"Rojo", "Verde", "Azul", "Amarillo", "Blanco"};

    private DataImporter() {
    }

    public static Result importCsv(Context context, Uri uri) throws Exception {
        AppDatabase db = AppDatabase.getInstance(context);
        Result result = new Result();

        try (InputStream inputStream = context.getContentResolver().openInputStream(uri)) {
            if (inputStream == null) {
                throw new IllegalArgumentException("No se pudo abrir el archivo");
            }
            BufferedReader reader = new BufferedReader(
                    new InputStreamReader(inputStream, StandardCharsets.UTF_8));

            String firstLine = reader.readLine();
            if (firstLine == null) {
                throw new IllegalArgumentException("El archivo está vacío");
            }
            if (!firstLine.isEmpty() && firstLine.charAt(0) == '\ufeff') {
                firstLine = firstLine.substring(1);
            }

            String lower = firstLine.toLowerCase(Locale.ROOT);
            if (lower.contains("cuentas simon") || lower.contains("simon_cuentas")) {
                importAccountsCsv(db, reader, firstLine, result);
            } else if (lower.contains("historial de partidas") || lower.contains("simon_partidas")) {
                importGamesCsv(db, reader, firstLine, result);
            } else if (lower.contains("informe resumen") || lower.contains("simon_resumen")) {
                importSummaryCsv(db, reader, firstLine, result);
            } else if (firstLine.contains("Contraseña") && firstLine.contains("Rol")
                    && !firstLine.contains("Fecha_partida")) {
                if (firstLine.contains("Partidas Simon") || firstLine.contains("Precision")) {
                    importSummaryCsv(db, reader, firstLine, result);
                } else {
                    importAccountsCsv(db, reader, firstLine, result);
                }
            } else if (firstLine.contains("Fecha_partida")) {
                importGamesCsv(db, reader, firstLine, result);
            } else {
                String line = firstLine;
                boolean handled = false;
                while (line != null) {
                    if (line.contains("Usuario;Contraseña;Rol")
                            || (line.contains("Contraseña") && line.contains("Rol")
                            && !line.contains("Fecha_partida") && !line.contains("Partidas"))) {
                        importAccountsCsv(db, reader, line, result);
                        handled = true;
                        break;
                    }
                    if (line.contains("Fecha_partida") && line.contains("Usuario")) {
                        importGamesCsv(db, reader, line, result);
                        handled = true;
                        break;
                    }
                    if (line.contains("Usuario") && (line.contains("Partidas Simon")
                            || line.contains("Precision"))) {
                        importSummaryCsv(db, reader, line, result);
                        handled = true;
                        break;
                    }
                    line = reader.readLine();
                }
                if (!handled) {
                    throw new IllegalArgumentException(
                            "Formato no reconocido. Usa simon_cuentas_…csv (cuentas y contraseñas), "
                                    + "simon_partidas_…csv o simon_resumen_…. El PDF no se puede importar.");
                }
            }
        }

        result.message = "Usuarios nuevos: " + result.usersCreated
                + " | Actualizados: " + result.usersUpdated
                + " | Partidas: " + result.gamesImported
                + " | Filas omitidas: " + result.rowsSkipped;
        return result;
    }

    private static void importAccountsCsv(
            AppDatabase db, BufferedReader reader, String firstLine, Result result) throws Exception {
        String header = firstLine;
        if (!header.contains("Contraseña")) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.contains("Usuario") && line.contains("Contraseña")) {
                    header = line;
                    break;
                }
            }
        }
        if (!header.contains("Contraseña")) {
            throw new IllegalArgumentException("No se encontró la cabecera de cuentas");
        }

        // Usuario;Contraseña;Rol;Edad
        String line;
        while ((line = reader.readLine()) != null) {
            line = line.trim();
            if (line.isEmpty() || line.startsWith("===") || line.startsWith("IMPORTANTE")) {
                continue;
            }
            String[] cols = splitCsv(line);
            if (cols.length < 3) {
                result.rowsSkipped++;
                continue;
            }
            String username = cols[0].trim();
            if (username.isEmpty() || "Usuario".equalsIgnoreCase(username)) {
                result.rowsSkipped++;
                continue;
            }
            String password = cols[1].trim();
            if (password.isEmpty()) {
                password = DEFAULT_IMPORT_PASSWORD;
            }
            String role = parseRole(cols[2]);
            int age = cols.length > 3 ? parseAge(cols[3]) : UserEntity.AGE_NOT_SET;
            if (UserEntity.ROLE_ADMIN.equals(role)) {
                age = UserEntity.AGE_NOT_SET;
            }
            upsertAccount(db, username, password, role, age, result);
        }
    }

    private static void importSummaryCsv(
            AppDatabase db, BufferedReader reader, String firstLine, Result result) throws Exception {
        String header = firstLine;
        if (!header.contains("Usuario")) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.contains("Usuario") && line.contains("Edad")) {
                    header = line;
                    break;
                }
            }
        }
        if (!header.contains("Usuario")) {
            throw new IllegalArgumentException("No se encontró la cabecera del resumen");
        }

        boolean hasPassword = header.contains("Contraseña");
        // Nuevo: Usuario;Contraseña;Edad;Rol;...
        // Antiguo: Usuario;Edad;Rol;...
        String line;
        while ((line = reader.readLine()) != null) {
            line = line.trim();
            if (line.isEmpty() || line.startsWith("===")) {
                continue;
            }
            String[] cols = splitCsv(line);
            if (cols.length < 2) {
                result.rowsSkipped++;
                continue;
            }
            String username = cols[0].trim();
            if (username.isEmpty() || "Usuario".equalsIgnoreCase(username)) {
                result.rowsSkipped++;
                continue;
            }

            String password;
            int age;
            String role;
            if (hasPassword && cols.length >= 4) {
                password = cols[1].trim();
                age = parseAge(cols[2]);
                role = parseRole(cols[3]);
            } else {
                password = DEFAULT_IMPORT_PASSWORD;
                age = parseAge(cols[1]);
                role = cols.length > 2 ? parseRole(cols[2]) : UserEntity.ROLE_USER;
            }
            if (password.isEmpty()) {
                password = DEFAULT_IMPORT_PASSWORD;
            }
            if (UserEntity.ROLE_ADMIN.equals(role)) {
                age = UserEntity.AGE_NOT_SET;
            } else {
                role = UserEntity.ROLE_USER;
            }
            upsertAccount(db, username, password, role, age, result);
        }
    }

    private static void importGamesCsv(
            AppDatabase db, BufferedReader reader, String firstLine, Result result) throws Exception {
        String header = firstLine;
        if (!header.contains("Fecha_partida")) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.contains("Fecha_partida") && line.contains("Usuario")) {
                    header = line;
                    break;
                }
            }
        }
        if (!header.contains("Fecha_partida")) {
            throw new IllegalArgumentException("No se encontró la cabecera de partidas");
        }

        Map<String, Integer> userIds = new HashMap<>();
        String line;
        while ((line = reader.readLine()) != null) {
            line = line.trim();
            if (line.isEmpty() || line.startsWith("===")) {
                continue;
            }
            String[] cols = splitCsv(line);
            if (cols.length < 9) {
                result.rowsSkipped++;
                continue;
            }
            String username = cols[0].trim();
            if (username.isEmpty() || "Usuario".equalsIgnoreCase(username)) {
                result.rowsSkipped++;
                continue;
            }

            int age = parseAge(cols[1]);
            Integer userId = userIds.get(username);
            if (userId == null) {
                userId = upsertAccount(db, username, DEFAULT_IMPORT_PASSWORD,
                        UserEntity.ROLE_USER, age, result);
                userIds.put(username, userId);
            }

            long playedAt = parseDate(cols[2]);
            String gameType = parseGameType(cols[3]);
            int completed = parseCompleted(cols[4]);
            int hits = parseIntSafe(cols[5], 0);
            int misses = parseIntSafe(cols[6], 0);
            int level = parseIntSafe(cols[7], 0);
            long durationMs = parseLongSafe(cols[8], 0);
            int expectedColor = cols.length > 10 ? parseColor(cols[10]) : -1;
            int pressedColor = cols.length > 11 ? parsePressedColor(cols[11]) : -1;
            String sessionDetail = "";
            String source = "csv_import";
            if (cols.length > 13 && !cols[13].trim().isEmpty()) {
                sessionDetail = cols[12].trim();
                source = cols[13].trim();
            } else if (cols.length > 12 && !cols[12].trim().isEmpty()) {
                source = cols[12].trim();
            }

            GameEntity game = new GameEntity(durationMs, hits, misses, level, source);
            game.playedAtMs = playedAt > 0 ? playedAt : System.currentTimeMillis();
            game.gameType = gameType;
            game.completed = completed;
            game.expectedColor = expectedColor;
            game.pressedColor = pressedColor;
            game.sessionDetail = sessionDetail;
            game.userId = userId;
            game.isSynced = false;
            db.gameDao().insert(game);
            result.gamesImported++;
        }
    }

    private static int upsertAccount(
            AppDatabase db,
            String username,
            String password,
            String role,
            int age,
            Result result) {
        UserEntity existing = db.userDao().getByUsername(username);
        int storedAge = age > 0 ? age : UserEntity.AGE_NOT_SET;
        if (UserEntity.ROLE_ADMIN.equals(role)) {
            storedAge = UserEntity.AGE_NOT_SET;
        }
        if (existing != null) {
            db.userDao().updateAccount(existing.id, password, role, storedAge);
            result.usersUpdated++;
            return existing.id;
        }
        long id = db.userDao().insert(new UserEntity(username, password, role, storedAge));
        result.usersCreated++;
        return (int) id;
    }

    private static String parseRole(String raw) {
        String t = raw.trim().toLowerCase(Locale.ROOT);
        if (t.contains("admin")) {
            return UserEntity.ROLE_ADMIN;
        }
        return UserEntity.ROLE_USER;
    }

    private static String[] splitCsv(String line) {
        java.util.ArrayList<String> parts = new java.util.ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                inQuotes = !inQuotes;
            } else if (c == ';' && !inQuotes) {
                parts.add(current.toString());
                current.setLength(0);
            } else {
                current.append(c);
            }
        }
        parts.add(current.toString());
        return parts.toArray(new String[0]);
    }

    private static int parseAge(String raw) {
        try {
            String t = raw.trim();
            if (t.isEmpty()) {
                return UserEntity.AGE_NOT_SET;
            }
            return Integer.parseInt(t);
        } catch (NumberFormatException e) {
            return UserEntity.AGE_NOT_SET;
        }
    }

    private static long parseDate(String raw) {
        try {
            Date date = DISPLAY_DATE.parse(raw.trim());
            return date != null ? date.getTime() : 0L;
        } catch (ParseException e) {
            return 0L;
        }
    }

    private static String parseGameType(String raw) {
        String t = raw.trim().toLowerCase(Locale.ROOT);
        if (t.contains("tarjeta")) {
            return GameTypes.TARJETAS;
        }
        return GameTypes.SIMON;
    }

    private static int parseCompleted(String raw) {
        String t = raw.trim().toLowerCase(Locale.ROOT);
        return t.contains("complet") ? 1 : 0;
    }

    private static int parseIntSafe(String raw, int fallback) {
        try {
            return Integer.parseInt(raw.trim());
        } catch (Exception e) {
            return fallback;
        }
    }

    private static long parseLongSafe(String raw, long fallback) {
        try {
            return Long.parseLong(raw.trim());
        } catch (Exception e) {
            return fallback;
        }
    }

    private static int parseColor(String raw) {
        String t = raw.trim();
        if (t.isEmpty()) {
            return -1;
        }
        for (int i = 0; i < COLOR_NAMES.length; i++) {
            if (COLOR_NAMES[i].equalsIgnoreCase(t)) {
                return i;
            }
        }
        return parseIntSafe(t, -1);
    }

    private static int parsePressedColor(String raw) {
        String t = raw.trim().toLowerCase(Locale.ROOT);
        if (t.isEmpty() || t.contains("agotado") || t.contains("tiempo")) {
            return -1;
        }
        return parseColor(raw);
    }
}
