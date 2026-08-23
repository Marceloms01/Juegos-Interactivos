package com.example.myapplication.export;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.os.Environment;

import androidx.annotation.NonNull;

import com.example.myapplication.data.GameEntity;
import com.example.myapplication.data.GameTypeStats;
import com.example.myapplication.data.GameTypes;
import com.example.myapplication.data.LevelDistribution;
import com.example.myapplication.data.StatsHelper;
import com.example.myapplication.data.UserEntity;
import com.example.myapplication.data.UserGameStats;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Collections;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Genera copias de seguridad en CSV (hoja de cálculo) y PDF,
 * incluyendo datos de gráficos (aciertos/fallos y niveles).
 */
public final class DataExporter {

    public static final class ChartData {
        public final List<GameTypeStats> byGameType;
        public final List<LevelDistribution> simonLevels;
        public final List<LevelDistribution> tarjetasLevels;
        public final int[] simonColorHits;
        public final int[] simonColorMisses;
        public final int[] tarjetasAnimalHits;
        public final int[] tarjetasAnimalMisses;

        public ChartData(
                List<GameTypeStats> byGameType,
                List<LevelDistribution> simonLevels,
                List<LevelDistribution> tarjetasLevels) {
            this(byGameType, simonLevels, tarjetasLevels, null, null, null, null);
        }

        public ChartData(
                List<GameTypeStats> byGameType,
                List<LevelDistribution> simonLevels,
                List<LevelDistribution> tarjetasLevels,
                int[] simonColorHits,
                int[] simonColorMisses,
                int[] tarjetasAnimalHits,
                int[] tarjetasAnimalMisses) {
            this.byGameType = byGameType != null ? byGameType : Collections.emptyList();
            this.simonLevels = simonLevels != null ? simonLevels : Collections.emptyList();
            this.tarjetasLevels = tarjetasLevels != null ? tarjetasLevels : Collections.emptyList();
            this.simonColorHits = simonColorHits != null ? simonColorHits : new int[5];
            this.simonColorMisses = simonColorMisses != null ? simonColorMisses : new int[5];
            this.tarjetasAnimalHits = tarjetasAnimalHits != null ? tarjetasAnimalHits : new int[5];
            this.tarjetasAnimalMisses = tarjetasAnimalMisses != null ? tarjetasAnimalMisses : new int[5];
        }
    }

    public static final class ExportBundle {
        public final File accountsCsv;
        public final File summaryCsv;
        public final File gamesCsv;
        public final File chartsCsv;
        public final File pdf;

        public ExportBundle(File accountsCsv, File summaryCsv, File gamesCsv, File chartsCsv, File pdf) {
            this.accountsCsv = accountsCsv;
            this.summaryCsv = summaryCsv;
            this.gamesCsv = gamesCsv;
            this.chartsCsv = chartsCsv;
            this.pdf = pdf;
        }
    }

    private static final SimpleDateFormat FILE_STAMP =
            new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault());
    private static final SimpleDateFormat DISPLAY_DATE =
            new SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault());
    private static final SimpleDateFormat REPORT_DATE =
            new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault());

    private DataExporter() {
    }

    public static File getExportDirectory(Context context) {
        File dir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS);
        if (dir == null) {
            dir = new File(context.getFilesDir(), "Documents");
        }
        if (!dir.exists()) {
            //noinspection ResultOfMethodCallIgnored
            dir.mkdirs();
        }
        return dir;
    }

    @NonNull
    public static ExportBundle exportAll(
            Context context,
            String exportedBy,
            List<UserEntity> allAccounts,
            List<UserGameStats> players,
            Map<Integer, List<GameEntity>> gamesByUser,
            Map<Integer, StatsHelper.Trend> trendsByUser,
            Map<Integer, ChartData> chartsByUser) throws IOException {

        String stamp = FILE_STAMP.format(new Date());
        File dir = getExportDirectory(context);

        File accountsCsv = new File(dir, "simon_cuentas_" + stamp + ".csv");
        File summaryCsv = new File(dir, "simon_resumen_" + stamp + ".csv");
        File gamesCsv = new File(dir, "simon_partidas_" + stamp + ".csv");
        File chartsCsv = new File(dir, "simon_graficos_" + stamp + ".csv");
        File pdf = new File(dir, "simon_informe_" + stamp + ".pdf");

        if (chartsByUser == null) {
            chartsByUser = new HashMap<>();
        }

        writeAccountsCsv(accountsCsv, exportedBy, allAccounts);
        writeSummaryCsv(summaryCsv, exportedBy, players, trendsByUser, allAccounts);
        writeGamesCsv(gamesCsv, exportedBy, players, gamesByUser);
        writeChartsCsv(chartsCsv, exportedBy, players, chartsByUser, gamesByUser);
        writePdf(pdf, exportedBy, players, gamesByUser, trendsByUser, chartsByUser);

        return new ExportBundle(accountsCsv, summaryCsv, gamesCsv, chartsCsv, pdf);
    }

    private static void writeAccountsCsv(
            File file,
            String exportedBy,
            List<UserEntity> allAccounts) throws IOException {

        try (OutputStreamWriter writer = new OutputStreamWriter(
                new FileOutputStream(file), StandardCharsets.UTF_8)) {
            writer.write('\ufeff');
            writer.write("Cuentas Simon ESP32 (copia de seguridad)\n");
            writer.write("Exportado por;" + csv(exportedBy) + "\n");
            writer.write("Fecha;" + csv(REPORT_DATE.format(new Date())) + "\n");
            writer.write("IMPORTANTE;Este archivo contiene contraseñas. Guardalo en un sitio seguro.\n\n");
            writer.write("Usuario;Contraseña;Rol;Edad\n");

            if (allAccounts != null) {
                for (UserEntity account : allAccounts) {
                    writer.write(csv(account.username) + ";"
                            + csv(account.password) + ";"
                            + csv(roleLabel(account.role)) + ";"
                            + ageValue(account.age) + "\n");
                }
            }
        }
    }

    private static void writeSummaryCsv(
            File file,
            String exportedBy,
            List<UserGameStats> players,
            Map<Integer, StatsHelper.Trend> trendsByUser,
            List<UserEntity> allAccounts) throws IOException {

        Map<String, String> passwordsByUsername = new HashMap<>();
        if (allAccounts != null) {
            for (UserEntity account : allAccounts) {
                passwordsByUsername.put(account.username, account.password);
            }
        }

        try (OutputStreamWriter writer = new OutputStreamWriter(
                new FileOutputStream(file), StandardCharsets.UTF_8)) {
            writer.write('\ufeff');
            writer.write("Informe resumen Simon ESP32\n");
            writer.write("Exportado por;" + csv(exportedBy) + "\n");
            writer.write("Fecha;" + csv(REPORT_DATE.format(new Date())) + "\n\n");
            writer.write("Usuario;Contraseña;Edad;Rol;Partidas Simon;Partidas Tarjetas;Partidas totales;"
                    + "Aciertos;Fallos;Precision_%;Tendencia\n");

            for (UserGameStats player : players) {
                if (UserEntity.ROLE_ADMIN.equals(player.role)) {
                    continue;
                }
                float accuracy = StatsHelper.accuracyPercent(player.totalHits, player.totalMisses);
                StatsHelper.Trend trend = trendsByUser.get(player.userId);
                String password = passwordsByUsername.get(player.username);
                if (password == null) {
                    password = "";
                }
                writer.write(csv(player.username) + ";"
                        + csv(password) + ";"
                        + ageValue(player.age) + ";"
                        + csv(roleLabel(player.role)) + ";"
                        + player.simonGames + ";"
                        + player.tarjetasGames + ";"
                        + player.totalGames + ";"
                        + player.totalHits + ";"
                        + player.totalMisses + ";"
                        + String.format(Locale.US, "%.1f", accuracy) + ";"
                        + csv(trendLabel(trend)) + "\n");
            }
        }
    }

    private static void writeGamesCsv(
            File file,
            String exportedBy,
            List<UserGameStats> players,
            Map<Integer, List<GameEntity>> gamesByUser) throws IOException {

        try (OutputStreamWriter writer = new OutputStreamWriter(
                new FileOutputStream(file), StandardCharsets.UTF_8)) {
            writer.write('\ufeff');
            writer.write("Historial de partidas Simon ESP32\n");
            writer.write("Exportado por;" + csv(exportedBy) + "\n");
            writer.write("Fecha;" + csv(REPORT_DATE.format(new Date())) + "\n\n");
            writer.write("Usuario;Edad;Fecha_partida;Juego;Resultado;Aciertos;Fallos;"
                    + "Nivel_o_intentos;Duracion_ms;Duracion;Color_esperado;Color_pulsado;Detalle_sesion;Fuente\n");

            for (UserGameStats player : players) {
                if (UserEntity.ROLE_ADMIN.equals(player.role)) {
                    continue;
                }
                List<GameEntity> games = gamesByUser.get(player.userId);
                if (games == null) {
                    continue;
                }
                for (GameEntity game : games) {
                    writer.write(csv(player.username) + ";"
                            + ageValue(player.age) + ";"
                            + csv(DISPLAY_DATE.format(new Date(game.playedAtMs))) + ";"
                            + csv(GameTypes.displayName(game.gameType)) + ";"
                            + csv(resultLabel(game)) + ";"
                            + game.patternsHit + ";"
                            + game.patternsMissed + ";"
                            + game.levelReached + ";"
                            + game.gameDurationMs + ";"
                            + csv(formatDuration(game.gameDurationMs)) + ";"
                            + colorLabel(game.expectedColor) + ";"
                            + pressedColorLabel(game.pressedColor) + ";"
                            + csv(game.sessionDetail) + ";"
                            + csv(game.source) + "\n");
                }
            }
        }
    }

    private static void writeChartsCsv(
            File file,
            String exportedBy,
            List<UserGameStats> players,
            Map<Integer, ChartData> chartsByUser,
            Map<Integer, List<GameEntity>> gamesByUser) throws IOException {

        try (OutputStreamWriter writer = new OutputStreamWriter(
                new FileOutputStream(file), StandardCharsets.UTF_8)) {
            writer.write('\ufeff');
            writer.write("Datos de graficos Simon ESP32\n");
            writer.write("Exportado por;" + csv(exportedBy) + "\n");
            writer.write("Fecha;" + csv(REPORT_DATE.format(new Date())) + "\n\n");

            writer.write("=== ACIERTOS Y FALLOS POR JUEGO ===\n");
            writer.write("Usuario;Edad;Juego;Aciertos;Fallos;Precision_%\n");
            for (UserGameStats player : players) {
                if (UserEntity.ROLE_ADMIN.equals(player.role)) {
                    continue;
                }
                ChartData charts = chartsByUser.get(player.userId);
                if (charts == null || charts.byGameType.isEmpty()) {
                    writer.write(csv(player.username) + ";"
                            + ageValue(player.age) + ";Sin datos;0;0;0\n");
                    continue;
                }
                for (GameTypeStats stats : charts.byGameType) {
                    float accuracy = StatsHelper.accuracyPercent(stats.hits, stats.misses);
                    writer.write(csv(player.username) + ";"
                            + ageValue(player.age) + ";"
                            + csv(GameTypes.displayName(stats.gameType)) + ";"
                            + stats.hits + ";"
                            + stats.misses + ";"
                            + String.format(Locale.US, "%.1f", accuracy) + "\n");
                }
            }

            writer.write("\n=== SIMON DICE - NIVELES SUPERADOS / ATASCADOS ===\n");
            writer.write("Usuario;Edad;Nivel;Partidas_totales;Superadas;Atascadas\n");
            for (UserGameStats player : players) {
                if (UserEntity.ROLE_ADMIN.equals(player.role)) {
                    continue;
                }
                ChartData charts = chartsByUser.get(player.userId);
                if (charts == null || charts.simonLevels.isEmpty()) {
                    writer.write(csv(player.username) + ";"
                            + ageValue(player.age) + ";Sin datos;0;0;0\n");
                    continue;
                }
                for (LevelDistribution level : charts.simonLevels) {
                    int stuck = level.gameCount - level.completedCount;
                    writer.write(csv(player.username) + ";"
                            + ageValue(player.age) + ";"
                            + level.levelReached + ";"
                            + level.gameCount + ";"
                            + level.completedCount + ";"
                            + stuck + "\n");
                }
            }

            writer.write("\n=== TARJETAS - INTENTOS AL COMPLETAR / DETENERSE ===\n");
            writer.write("Usuario;Edad;Intentos;Partidas_totales;Completadas;Detenidas\n");
            for (UserGameStats player : players) {
                if (UserEntity.ROLE_ADMIN.equals(player.role)) {
                    continue;
                }
                ChartData charts = chartsByUser.get(player.userId);
                if (charts == null || charts.tarjetasLevels.isEmpty()) {
                    writer.write(csv(player.username) + ";"
                            + ageValue(player.age) + ";Sin datos;0;0;0\n");
                    continue;
                }
                for (LevelDistribution level : charts.tarjetasLevels) {
                    int stuck = level.gameCount - level.completedCount;
                    writer.write(csv(player.username) + ";"
                            + ageValue(player.age) + ";"
                            + level.levelReached + ";"
                            + level.gameCount + ";"
                            + level.completedCount + ";"
                            + stuck + "\n");
                }
            }

            writer.write("\n=== SIMON DICE - ANALISIS POR NIVEL ===\n");
            writer.write("Usuario;Edad;Nivel;Intentos_totales;Partidas;Superados\n");
            for (UserGameStats player : players) {
                if (UserEntity.ROLE_ADMIN.equals(player.role)) {
                    continue;
                }
                List<GameEntity> games = gamesByUser != null ? gamesByUser.get(player.userId) : null;
                if (games == null) continue;
                int[][] levelStats = aggregateSimonLevelStats(games);
                for (int lv = 0; lv < 4; lv++) {
                    if (levelStats[lv][1] <= 0) continue;
                    writer.write(csv(player.username) + ";"
                            + ageValue(player.age) + ";"
                            + (lv + 1) + ";"
                            + levelStats[lv][0] + ";"
                            + levelStats[lv][1] + ";"
                            + levelStats[lv][2] + "\n");
                }
            }

            writer.write("\n=== TARJETAS - ACIERTOS Y FALLOS POR ANIMAL ===\n");
            writer.write("Usuario;Edad;Animal;Aciertos;Fallos\n");
            for (UserGameStats player : players) {
                if (UserEntity.ROLE_ADMIN.equals(player.role)) {
                    continue;
                }
                ChartData charts = chartsByUser.get(player.userId);
                if (charts == null) {
                    continue;
                }
                for (int i = 0; i < 5; i++) {
                    if (charts.tarjetasAnimalHits[i] == 0 && charts.tarjetasAnimalMisses[i] == 0) {
                        continue;
                    }
                    writer.write(csv(player.username) + ";"
                            + ageValue(player.age) + ";"
                            + csv(animalLabel(i)) + ";"
                            + charts.tarjetasAnimalHits[i] + ";"
                            + charts.tarjetasAnimalMisses[i] + "\n");
                }
            }
        }
    }

    private static void writePdf(
            File file,
            String exportedBy,
            List<UserGameStats> players,
            Map<Integer, List<GameEntity>> gamesByUser,
            Map<Integer, StatsHelper.Trend> trendsByUser,
            Map<Integer, ChartData> chartsByUser) throws IOException {

        PdfDocument document = new PdfDocument();
        Paint titlePaint = new Paint();
        titlePaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        titlePaint.setTextSize(16f);
        titlePaint.setAntiAlias(true);

        Paint sectionPaint = new Paint();
        sectionPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        sectionPaint.setTextSize(12f);
        sectionPaint.setAntiAlias(true);

        Paint bodyPaint = new Paint();
        bodyPaint.setTextSize(10f);
        bodyPaint.setAntiAlias(true);

        Paint smallPaint = new Paint();
        smallPaint.setTextSize(9f);
        smallPaint.setAntiAlias(true);

        Paint barHits = new Paint();
        barHits.setColor(Color.parseColor("#2E7D32"));
        barHits.setStyle(Paint.Style.FILL);

        Paint barMisses = new Paint();
        barMisses.setColor(Color.parseColor("#C62828"));
        barMisses.setStyle(Paint.Style.FILL);

        final int pageWidth = 595;
        final int pageHeight = 842;
        final int left = 40;
        final int right = pageWidth - 40;
        final float lineHeight = 14f;
        final float barMaxWidth = right - left - 120f;

        class PageState {
            PdfDocument.Page page;
            Canvas canvas;
            float y;
            int pageNumber = 1;
        }

        PageState state = new PageState();
        PdfDocument.PageInfo pageInfo =
                new PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create();
        state.page = document.startPage(pageInfo);
        state.canvas = state.page.getCanvas();
        state.y = 50f;

        Runnable newPage = () -> {
            document.finishPage(state.page);
            state.pageNumber++;
            PdfDocument.PageInfo info =
                    new PdfDocument.PageInfo.Builder(pageWidth, pageHeight, state.pageNumber).create();
            state.page = document.startPage(info);
            state.canvas = state.page.getCanvas();
            state.y = 50f;
        };

        state.canvas.drawText("Informe Simon ESP32 — Copia de seguridad", left, state.y, titlePaint);
        state.y += 22f;
        state.canvas.drawText("Exportado por: " + exportedBy, left, state.y, bodyPaint);
        state.y += lineHeight;
        state.canvas.drawText("Fecha: " + REPORT_DATE.format(new Date()), left, state.y, bodyPaint);
        state.y += 24f;
        state.canvas.drawText("1. Resumen de jugadores", left, state.y, titlePaint);
        state.y += 20f;

        for (UserGameStats player : players) {
            if (UserEntity.ROLE_ADMIN.equals(player.role)) {
                continue;
            }
            if (state.y > pageHeight - 80) {
                newPage.run();
            }

            float accuracy = StatsHelper.accuracyPercent(player.totalHits, player.totalMisses);
            StatsHelper.Trend trend = trendsByUser.get(player.userId);
            String age = player.age > 0 ? player.age + " años" : "sin edad";

            state.canvas.drawText(player.username + " (" + age + ")", left, state.y, bodyPaint);
            state.y += lineHeight;
            state.canvas.drawText("Simón: " + player.simonGames
                    + "  |  Tarjetas: " + player.tarjetasGames
                    + "  |  Aciertos: " + player.totalHits
                    + "  |  Fallos: " + player.totalMisses, left, state.y, smallPaint);
            state.y += lineHeight;
            state.canvas.drawText(String.format(Locale.getDefault(),
                    "Precisión: %.1f%%  |  Tendencia: %s", accuracy, trendLabel(trend)),
                    left, state.y, smallPaint);
            state.y += 18f;
        }

        if (state.y > pageHeight - 100) {
            newPage.run();
        }
        state.y += 8f;
        state.canvas.drawText("2. Graficos por jugador", left, state.y, titlePaint);
        state.y += 20f;

        for (UserGameStats player : players) {
            if (UserEntity.ROLE_ADMIN.equals(player.role)) {
                continue;
            }
            ChartData charts = chartsByUser.get(player.userId);
            if (charts == null) {
                charts = new ChartData(null, null, null);
            }

            if (state.y > pageHeight - 160) {
                newPage.run();
            }

            state.canvas.drawText(player.username, left, state.y, sectionPaint);
            state.y += 16f;

            // Hits/misses by game
            state.canvas.drawText("Aciertos vs fallos", left, state.y, bodyPaint);
            state.y += 12f;
            GameTypeStats simon = findType(charts.byGameType, GameTypes.SIMON);
            GameTypeStats tarjetas = findType(charts.byGameType, GameTypes.TARJETAS);
            int maxHitsMisses = Math.max(1, Math.max(
                    Math.max(simon.hits + simon.misses, tarjetas.hits + tarjetas.misses),
                    Math.max(simon.hits, Math.max(simon.misses, Math.max(tarjetas.hits, tarjetas.misses)))));

            state.y = drawLabeledBar(state.canvas, left, state.y, "Simon aciertos", simon.hits,
                    maxHitsMisses, barMaxWidth, barHits, smallPaint);
            state.y = drawLabeledBar(state.canvas, left, state.y, "Simon fallos", simon.misses,
                    maxHitsMisses, barMaxWidth, barMisses, smallPaint);
            state.y = drawLabeledBar(state.canvas, left, state.y, "Tarjetas aciertos", tarjetas.hits,
                    maxHitsMisses, barMaxWidth, barHits, smallPaint);
            state.y = drawLabeledBar(state.canvas, left, state.y, "Tarjetas fallos", tarjetas.misses,
                    maxHitsMisses, barMaxWidth, barMisses, smallPaint);
            state.y += 8f;

            if (state.y > pageHeight - 120) {
                newPage.run();
            }

            state.canvas.drawText("Simon — niveles superados / atascados", left, state.y, bodyPaint);
            state.y += 12f;
            if (charts.simonLevels.isEmpty()) {
                state.canvas.drawText("Sin datos", left, state.y, smallPaint);
                state.y += lineHeight;
            } else {
                int maxLevelCount = 1;
                for (LevelDistribution level : charts.simonLevels) {
                    maxLevelCount = Math.max(maxLevelCount, level.gameCount);
                }
                for (LevelDistribution level : charts.simonLevels) {
                    if (state.y > pageHeight - 50) {
                        newPage.run();
                    }
                    int stuck = level.gameCount - level.completedCount;
                    state.y = drawLabeledBar(state.canvas, left, state.y,
                            "Nivel " + level.levelReached + " superado", level.completedCount,
                            maxLevelCount, barMaxWidth, barHits, smallPaint);
                    state.y = drawLabeledBar(state.canvas, left, state.y,
                            "Nivel " + level.levelReached + " atascado", stuck,
                            maxLevelCount, barMaxWidth, barMisses, smallPaint);
                }
            }
            state.y += 8f;

            if (state.y > pageHeight - 120) {
                newPage.run();
            }

            state.canvas.drawText("Tarjetas — intentos completar / detener", left, state.y, bodyPaint);
            state.y += 12f;
            if (charts.tarjetasLevels.isEmpty()) {
                state.canvas.drawText("Sin datos", left, state.y, smallPaint);
                state.y += lineHeight;
            } else {
                int maxAttempts = 1;
                for (LevelDistribution level : charts.tarjetasLevels) {
                    maxAttempts = Math.max(maxAttempts, level.gameCount);
                }
                for (LevelDistribution level : charts.tarjetasLevels) {
                    if (state.y > pageHeight - 50) {
                        newPage.run();
                    }
                    int stuck = level.gameCount - level.completedCount;
                    state.y = drawLabeledBar(state.canvas, left, state.y,
                            level.levelReached + " int. completado", level.completedCount,
                            maxAttempts, barMaxWidth, barHits, smallPaint);
                    state.y = drawLabeledBar(state.canvas, left, state.y,
                            level.levelReached + " int. detenido", stuck,
                            maxAttempts, barMaxWidth, barMisses, smallPaint);
                }
            }
            state.y += 8f;

            if (state.y > pageHeight - 120) {
                newPage.run();
            }
            state.canvas.drawText("Simon — analisis por nivel", left, state.y, bodyPaint);
            state.y += 12f;
            List<GameEntity> playerGames = gamesByUser.get(player.userId);
            int[][] levelStats = aggregateSimonLevelStats(playerGames);
            boolean hasSimonLevelData = false;
            for (int lv = 0; lv < 4; lv++) {
                if (levelStats[lv][1] <= 0) continue;
                hasSimonLevelData = true;
                if (state.y > pageHeight - 50) {
                    newPage.run();
                }
                state.canvas.drawText(String.format(Locale.getDefault(),
                        "Nivel %d: %d intentos en %d partidas, superado %d veces",
                        lv + 1, levelStats[lv][0], levelStats[lv][1], levelStats[lv][2]),
                        left, state.y, smallPaint);
                state.y += lineHeight;
            }
            if (!hasSimonLevelData) {
                state.canvas.drawText("Sin datos por nivel", left, state.y, smallPaint);
                state.y += lineHeight;
            }
            state.y += 8f;

            if (state.y > pageHeight - 120) {
                newPage.run();
            }
            state.canvas.drawText("Tarjetas — aciertos/fallos por animal", left, state.y, bodyPaint);
            state.y += 12f;
            int maxAnimal = 1;
            for (int i = 0; i < 5; i++) {
                maxAnimal = Math.max(maxAnimal,
                        Math.max(charts.tarjetasAnimalHits[i], charts.tarjetasAnimalMisses[i]));
            }
            for (int i = 0; i < 5; i++) {
                if (charts.tarjetasAnimalHits[i] == 0 && charts.tarjetasAnimalMisses[i] == 0) {
                    continue;
                }
                if (state.y > pageHeight - 50) {
                    newPage.run();
                }
                state.y = drawLabeledBar(state.canvas, left, state.y,
                        animalLabel(i) + " aciertos", charts.tarjetasAnimalHits[i],
                        maxAnimal, barMaxWidth, barHits, smallPaint);
                state.y = drawLabeledBar(state.canvas, left, state.y,
                        animalLabel(i) + " fallos", charts.tarjetasAnimalMisses[i],
                        maxAnimal, barMaxWidth, barMisses, smallPaint);
            }
            state.y += 18f;
        }

        if (state.y > pageHeight - 60) {
            newPage.run();
        }
        state.canvas.drawText("3. Historial de partidas", left, state.y, titlePaint);
        state.y += 20f;

        for (UserGameStats player : players) {
            if (UserEntity.ROLE_ADMIN.equals(player.role)) {
                continue;
            }
            List<GameEntity> games = gamesByUser.get(player.userId);
            if (games == null || games.isEmpty()) {
                continue;
            }

            if (state.y > pageHeight - 80) {
                newPage.run();
            }

            state.canvas.drawText("Jugador: " + player.username, left, state.y, bodyPaint);
            state.y += lineHeight;

            for (GameEntity game : games) {
                if (state.y > pageHeight - 50) {
                    newPage.run();
                    state.canvas.drawText("Jugador: " + player.username + " (cont.)", left, state.y, bodyPaint);
                    state.y += lineHeight;
                }

                String line = DISPLAY_DATE.format(new Date(game.playedAtMs))
                        + " | " + GameTypes.displayName(game.gameType)
                        + " | " + resultLabel(game)
                        + " | A:" + game.patternsHit
                        + " F:" + game.patternsMissed
                        + " | N/I:" + game.levelReached
                        + " | " + formatDuration(game.gameDurationMs);
                state.canvas.drawText(truncate(line, right - left, smallPaint), left, state.y, smallPaint);
                state.y += lineHeight;
            }
            state.y += 10f;
        }

        document.finishPage(state.page);

        try (FileOutputStream out = new FileOutputStream(file)) {
            document.writeTo(out);
        } finally {
            document.close();
        }
    }

    private static float drawLabeledBar(
            Canvas canvas,
            float left,
            float y,
            String label,
            int value,
            int maxValue,
            float maxWidth,
            Paint barPaint,
            Paint textPaint) {
        canvas.drawText(label + " (" + value + ")", left, y, textPaint);
        y += 4f;
        float width = maxValue <= 0 ? 0f : (value / (float) maxValue) * maxWidth;
        RectF rect = new RectF(left, y, left + Math.max(2f, width), y + 8f);
        if (value > 0) {
            canvas.drawRect(rect, barPaint);
        }
        return y + 16f;
    }

    private static GameTypeStats findType(List<GameTypeStats> list, String gameType) {
        if (list != null) {
            for (GameTypeStats stats : list) {
                if (gameType.equals(stats.gameType)) {
                    return stats;
                }
            }
        }
        GameTypeStats empty = new GameTypeStats();
        empty.gameType = gameType;
        empty.hits = 0;
        empty.misses = 0;
        return empty;
    }

    private static String truncate(String text, float maxWidth, Paint paint) {
        if (paint.measureText(text) <= maxWidth) {
            return text;
        }
        String ellipsis = "...";
        int end = text.length();
        while (end > 0 && paint.measureText(text.substring(0, end) + ellipsis) > maxWidth) {
            end--;
        }
        return text.substring(0, Math.max(0, end)) + ellipsis;
    }

    private static String csv(String value) {
        if (value == null) {
            return "";
        }
        String escaped = value.replace("\"", "\"\"");
        if (escaped.contains(";") || escaped.contains("\"") || escaped.contains("\n")) {
            return "\"" + escaped + "\"";
        }
        return escaped;
    }

    private static String ageValue(int age) {
        return age > 0 ? String.valueOf(age) : "";
    }

    private static String roleLabel(String role) {
        return UserEntity.ROLE_ADMIN.equals(role) ? "Administrador" : "Usuario";
    }

    private static String trendLabel(StatsHelper.Trend trend) {
        if (trend == null) {
            return "Datos insuficientes";
        }
        switch (trend) {
            case IMPROVING:
                return "Mejorando";
            case DECLINING:
                return "Empeorando";
            case STABLE:
                return "Estable";
            default:
                return "Datos insuficientes";
        }
    }

    private static String resultLabel(GameEntity game) {
        return game.completed == 1 ? "Completado" : "Detenido";
    }

    private static String formatDuration(long durationMs) {
        long totalSeconds = durationMs / 1000;
        long minutes = totalSeconds / 60;
        long seconds = totalSeconds % 60;
        if (minutes > 0) {
            return minutes + " min " + seconds + " s";
        }
        return seconds + " s";
    }

    private static final String[] COLOR_NAMES = {"Rojo", "Verde", "Azul", "Amarillo", "Blanco"};
    private static final String[] ANIMAL_NAMES = {"Perro", "Vaca", "Rana", "Gallo", "Gato"};

    private static String colorLabel(int index) {
        if (index < 0) {
            return "";
        }
        if (index < COLOR_NAMES.length) {
            return COLOR_NAMES[index];
        }
        return String.valueOf(index);
    }

    private static String pressedColorLabel(int index) {
        if (index < 0) {
            return "Tiempo agotado";
        }
        return colorLabel(index);
    }

    private static String animalLabel(int index) {
        if (index < 0) {
            return "";
        }
        if (index < ANIMAL_NAMES.length) {
            return ANIMAL_NAMES[index];
        }
        return String.valueOf(index);
    }

    /** [levelIndex][0]=intentos, [1]=partidas, [2]=superados */
    private static int[][] aggregateSimonLevelStats(List<GameEntity> games) {
        int[][] stats = new int[4][3];
        if (games == null) {
            return stats;
        }
        for (GameEntity game : games) {
            if (!GameTypes.SIMON.equals(game.gameType)) {
                continue;
            }
            mergeSimonLevelStats(stats, game.sessionDetail);
        }
        return stats;
    }

    private static void mergeSimonLevelStats(int[][] stats, String sessionDetail) {
        if (sessionDetail == null || sessionDetail.isEmpty()) {
            return;
        }
        int ldIndex = sessionDetail.indexOf("LD=");
        if (ldIndex < 0) {
            return;
        }
        String ld = sessionDetail.substring(ldIndex + 3);
        int pipe = ld.indexOf('|');
        if (pipe >= 0) {
            ld = ld.substring(0, pipe);
        }
        String[] chunks = ld.split(";");
        for (String chunk : chunks) {
            String[] fields = chunk.split(",");
            if (fields.length < 6) {
                continue;
            }
            int level = parseIntSafe(fields[0], 0) - 1;
            if (level < 0 || level >= 4) {
                continue;
            }
            stats[level][0] += parseIntSafe(fields[2], 0);
            stats[level][1]++;
            if (parseIntSafe(fields[5], 0) == 1) {
                stats[level][2]++;
            }
        }
    }

    private static int parseIntSafe(String raw, int fallback) {
        if (raw == null) {
            return fallback;
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }
}
