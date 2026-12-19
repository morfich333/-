package dev.alphaecho.client;

import dev.alphaecho.AlphaEchoConfig;
import dev.alphaecho.AlphaEchoMod;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.Set;

/**
 * Сюжетная система файлов Alpha Echo в папке Desktop/AlphaEcho_Logs/:
 * - 8 подробных записей дневника (Day1.log ... Day7.log, CORRUPTED.log)
 * - README_CACHE.txt (введение в расследование)
 * - archive/ с 4 реально решаемыми шифрами (Цезарь, Морзе, HEX, Base64),
 *   картой-схемой corrupted_map.txt и таблицей сессий shift_log.csv
 * - FINAL_MESSAGE.log (истинная концовка после /alphaecho purge <код>)
 * Никакие пользовательские файлы не читаются и не перезаписываются.
 */
public final class DesktopLogWriter {
    public record LogEntry(String fileName, String title, String[] lines) {}

    public static final LogEntry[] ENTRIES = {
            new LogEntry(
                    "Day1.log",
                    "[Alpha 1.0.16_02] День 1 — Чистый лист",
                    new String[]{
                            "14 августа 2010. Запустил тестовую сборку 1.0.16_02.",
                            "Заказчик просил проверить старую систему сохранений",
                            "перед закрытием ветки. Мир загрузился мгновенно.",
                            "",
                            "Трава тут странно яркая, прямо кислотная, а горизонт",
                            "утопает в мягком бледно-синем тумане. Даже уютно.",
                            "Только спринта нет, и еда лечит здоровье напрямую.",
                            "",
                            "Показалось, что в папке кэша уже лежал старый файл",
                            "от прошлого запуска. Странно: имя тестера — PLAYER-04,",
                            "хотя я только зашёл. Спишу на баг индексации.",
                            "",
                            "[Подсказка: проверь папку Desktop/AlphaEcho_Logs/archive/]"
                    }
            ),
            new LogEntry(
                    "Day2.log",
                    "[Alpha 1.0.16_02] День 2 — То, что я не строил",
                    new String[]{
                            "15 августа 2010. Утром вышел за деревом и замер.",
                            "В сорока блоках от лагеря стоит кирпичная пирамида.",
                            "Высокая, ровная, 11 на 11. Вчера там было пустое поле.",
                            "",
                            "Внутри пусто — только один факел на полу и сундук",
                            "со сломанной кассетой. А на дубе за холмом пропала",
                            "вся листва, и земля под ним стала бледной и холодной.",
                            "",
                            "Нашёл в кэше повреждённый фрагмент: cipher_caesar.enc.",
                            "Помню, в отладке использовали сдвиг +3 по обычному",
                            "русскому алфавиту (33 буквы, вместе с Ё). Если сдвинуть",
                            "обратно на -3 — должно прочитаться."
                    }
            ),
            new LogEntry(
                    "Day3.log",
                    "[Alpha 1.0.16_02] День 3 — Коридор 2x2",
                    new String[]{
                            "17 августа 2010. Полез в шахту за железом и наткнулся",
                            "на идеально прямой тоннель 2 на 2 блока. Факелы стоят",
                            "ровно через каждые пять шагов, как по линейке.",
                            "",
                            "В самом конце тоннеля стена из мерцающего чёрно-белого",
                            "шума. Я попытался разбить один блок — в комнате мигнул",
                            "экран, и все факелы за моей спиной разом погасли.",
                            "",
                            "После перезапуска рядом с логами появился файл",
                            "cipher_morse.txt и странная схема corrupted_map.txt.",
                            "Точки и тире — классическая азбука Морзе (английский",
                            "алфавит). Слэш «/» отделяет слова."
                    }
            ),
            new LogEntry(
                    "Day4.log",
                    "[Alpha 1.0.16_02] День 4 — Белая улыбка",
                    new String[]{
                            "19 августа 2010. Теперь я уверен: в мире есть кто-то ещё.",
                            "Не игрок и не моб. Я увидел его в пепельном тумане —",
                            "слишком высокий, угольно-чёрный, руки почти до земли.",
                            "",
                            "Самое жуткое — лицо. Две асимметричные белые точки",
                            "и растянутый до краёв головы оскал. Когда я хотел",
                            "убежать, камера сама повернулась на него. Пять секунд",
                            "я не мог отвести взгляд. В этот момент в моём рюкзаке",
                            "все вещи сами поменялись местами. Он не бил — он",
                            "буквально перебирал мой инвентарь, сверяя слоты.",
                            "",
                            "После встречи выгрузился cipher_hex.dat — это пары",
                            "шестнадцатеричных байтов (ASCII HEX / Base16)."
                    }
            ),
            new LogEntry(
                    "Day5.log",
                    "[Alpha 1.0.16_02] День 5 — Сверка слотов",
                    new String[]{
                            "22 августа 2010. Я открыл shift_log.csv. Посмотрите",
                            "на строки: PLAYER-01, PLAYER-02 и PLAYER-03 успешно",
                            "удалили свои тестовые миры. А напротив PLAYER-04 стоит",
                            "статус STUCK. Осталось 14 336 байт, хеш лица: MISSING.",
                            "",
                            "Понимаете? Этот силуэт — не демон. Это пустой слот",
                            "игрока, который застрял без текстуры и годами пытался",
                            "дорисовать себе лицо по обрывкам описания в коде:",
                            "«светлые глаза и широкая улыбка». Просто вышло... не так.",
                            "",
                            "И в рюкзак он лезет не из злости. Он ищет мой старый",
                            "маркер, чтобы понять, настоящий я человек или копия."
                    }
            ),
            new LogEntry(
                    "Day6.log",
                    "[Alpha 1.0.16_02] День 6 — Одинокая дверь",
                    new String[]{
                            "25 августа 2010. Нашёл в поле голую стену с дверью.",
                            "За ней ничего нет — только трава. Но когда я встал",
                            "в проёме, небо на секунду потемнело до тусклой крови.",
                            "",
                            "На тумбочке в комнате наблюдения лежала ещё одна",
                            "табличка, не моим почерком: «ОН УЖЕ БЛИЖЕ».",
                            "Он действительно стоит ближе с каждым днём.",
                            "Сначала в 23 блоках. Потом в 17. Вчера — почти в 14.",
                            "",
                            "Осталась последняя часть ключа в cipher_base64.b64.",
                            "Это обычная строка Base64 (UTF-8). В ней указан конец."
                    }
            ),
            new LogEntry(
                    "Day7.log",
                    "[Alpha 1.0.16_02] День 7 — Перед очисткой",
                    new String[]{
                            "29 августа 2010. Если ты дочитал до этого файла —",
                            "значит, ты собрал почти всё. Осталось только сложить",
                            "четыре цифры из четырёх файлов в папке archive/:",
                            "  1) cipher_caesar.enc  (Цезарь, сдвиг -3)",
                            "  2) cipher_morse.txt   (Морзе -> латиница)",
                            "  3) cipher_hex.dat     (HEX / Base16 -> ASCII)",
                            "  4) cipher_base64.b64  (Base64 -> UTF-8)",
                            "",
                            "Собери цифры по порядку и выполни команду очистки",
                            "прямо в чате игры. Не ошибись — на неверный код",
                            "срабатывает принудительная сверка."
                    }
            ),
            new LogEntry(
                    "CORRUPTED.log",
                    "[0x0004] ЗАПИСЬ ПОВРЕЖДЕНА — PLAYER-04",
                    new String[]{
                            "ПОДОЖДИ. НЕ СЛУШАЙ ЧАСТЬ 7.",
                            "...НЕТ. СЛУШАЙ.",
                            "МЫ НЕ ЗНАЕМ, ЧТО ОСТАНЕТСЯ, КОГДА КЭШ ОЧИСТИТСЯ.",
                            "",
                            "ОДИН РАЗ ОН СТОЯЛ ТАК БЛИЗКО, ЧТО Я УВИДЕЛ ПРОРЕЗИ",
                            "МЕЖДУ ЕГО БЕЛЫМИ ЗУБАМИ. ЭТО НЕ МАСКА.",
                            "ЭТО ОН ПЫТАЕТСЯ НЕ ЗАБЫТЬ, КАК ВЫГЛЯДЯТ ЛЮДИ.",
                            "",
                            "ВВЕДИ ЧЕТЫРЕ ЦИФРЫ. ЗАВЕРШИ СМЕНУ ЗА МЕНЯ.",
                            "Я УСТАЛ ЖДАТЬ В ТУМАНЕ."
                    }
            )
    };

    private static final String README_CACHE = """
            ========================================
            ALPHA 1.0.16_02 — ЛОКАЛЬНЫЙ КЭШ АРХИВА
            ========================================

            Эта папка создаётся модом Alpha Echo по мере
            прохождения сюжета. Здесь появляются дневники
            и зашифрованные фрагменты предыдущего тестера
            (PLAYER-04).

            Цель расследования:
              1. Выживай и находи структуры / кассеты echo_log.
              2. Изучай появляющиеся файлы Day1.log ... Day7.log.
              3. Расшифруй 4 файла в подпапке archive/:
                   - cipher_caesar.enc
                   - cipher_morse.txt
                   - cipher_hex.dat
                   - cipher_base64.b64
              4. Сложи 4 найденные цифры в единый код и введи
                 секретную команду очистки в чате игры.

            Осторожно: неверный код привлекает Улыбающегося.
            Отключить создание файлов можно в конфиге:
              config/alphaecho-common.toml -> writeDesktopLogs = false
            """;

    private static final String SHIFT_LOG_CSV = """
            DATE,TESTER_ID,BUILD,WORLD_DELETE,BYTES_LEFT,FACE_HASH,INVENTORY_READS,STATUS
            2010-08-14,PLAYER-01,1.0.16_02,OK,0,9A4F2C1E,0,CLOSED
            2010-08-15,PLAYER-02,1.0.16_02,OK,0,41BC80D3,0,CLOSED
            2010-08-16,PLAYER-03,1.0.16_02,OK,0,E772A190,0,CLOSED
            2010-08-17,PLAYER-04,1.0.16_02,FAILED,14336,MISSING,12,STUCK
            2010-08-22,PLAYER-04,1.0.16_02,FAILED,14336,MISSING,29,STUCK
            2010-08-29,PLAYER-04,1.0.16_02,FAILED,14336,RECONSTRUCTING,47,ACTIVE_ECHO
            """;

    private static final String CORRUPTED_MAP = """
            ==== СХЕМА ПОВРЕЖДЁННОГО КЭША (1.0.16_02) ====

                  [N]
                   |        (БЕЗЛИСТВЕННЫЙ ДУБ)
                   |               \\
               [ТУННЕЛЬ 2x2]        *--- песок / бледный камень
               == == == == [] <-- [static_block / край файла]
                   |
              [ПИРАМИДА 11x11]     [ОДИНОКАЯ ДВЕРЬ]
              (кирпич / факел)     (выход в пустоту)
                   \\                    /
                    \\                  /
                  [КОМНАТА НАБЛЮДЕНИЯ]
                  |  [белая кровать] |
                  |  [табличка]      |
                  +---- [PLAYER-04]--+
                         (0x0004)

            ПРИМЕЧАНИЕ: все 4 цифры ключа разнесены по archive/.
            """;

    // Программно проверенные шифротексты (код: 7394)
    private static final String CIPHER_CAESAR = """
            === ФРАГМЕНТ 1 / 4 ===
            Метод: Цезарь (русский алфавит с Ё, 33 буквы).
            Подсказка: в оригинале использован сдвиг +3.

            ТЗУЕГВ ЩЛЧУГ: 7
            СРС РЗ ОСПГЗХ ПЛУ
            СРС ЛЬЗХ ЕЮШСЖ Е ТЛУГПЛЖЗ
            """;

    private static final String CIPHER_MORSE = """
            === ФРАГМЕНТ 2 / 4 ===
            Метод: международная азбука Морзе (латиница).
            Разделитель слов: /

            ... . -.-. --- -. -.. / -.. .. --. .. - / .. ... / ...--
            .-.. --- --- -.- / .. -. ... .. -.. . / - .... . / - ..- -. -. . .-..
            """;

    private static final String CIPHER_HEX = """
            === ФРАГМЕНТ 3 / 4 ===
            Метод: шестнадцатеричный дамп ASCII (HEX / Base16).

            54 48 49 52 44 20 44 49 47 49 54 20
            3D 20 39 0A 48 45 20 49 53 20 4E 4F
            54 20 41 4E 20 45 4E 45 4D 59 0A 48
            45 20 49 53 20 41 4E 20 45 4D 50 54
            59 20 53 4C 4F 54
            """;

    private static final String CIPHER_BASE64 = """
            === ФРАГМЕНТ 4 / 4 ===
            Метод: Base64 (UTF-8).

            0KfQldCi0JLQldCg0KLQkNCvINCm0JjQpNCg0JA6IDQK0JLQktCV0JTQmCDQkiDQmNCT0KDQlTogL2FscGhhZWNobyBwdXJnZSA3Mzk0CtCd0JUg0JLQldCg0Kwg0KPQm9Cr0JHQmtCV
            """;

    private static final String EMERGENCY_LOG = """
            ========================================
            [CRITICAL] ЦЕЛОСТНОСТЬ МИРА НАРУШЕНА
            ========================================

            Повреждение чанков перешло в активную фазу.
            Листва исчезает, земля превращается в шум и провалы.

            Если ты ещё не собрал 4 цифры из папки archive/ —
            сейчас самое время:
              1) cipher_caesar.enc
              2) cipher_morse.txt
              3) cipher_hex.dat
              4) cipher_base64.b64

            Введи собранный код в чате: /alphaecho purge <код>
            Иначе мир окончательно сотрёт себя.
            """;

    private static final String FINAL_MESSAGE = """
            ========================================
            [Alpha 1.0.16_02] КЭШ УСПЕШНО ОЧИЩЕН
            ========================================

            Спасибо.

            Серьёзно — я думал, что никто никогда не дойдёт
            до четвёртого фрагмента и не закроет эту сессию.

            Улыбка исчезла. Туман снова обычный и спокойный.
            Впервые за столько лет мне не нужно смотреть
            издалека и перебирать чужие вещи, чтобы вспомнить,
            кто я.

            Смена PLAYER-04: CLOSED.
            Осталось байт: 0.
            """;

    private static final Set<String> WRITTEN_THIS_SESSION = new HashSet<>();

    private DesktopLogWriter() {}

    public static LogEntry getEntry(int index) {
        return ENTRIES[Math.max(0, Math.min(ENTRIES.length - 1, index))];
    }

    public static void writeLogOnce(int index, boolean notifyChat) {
        if (!AlphaEchoConfig.WRITE_DESKTOP_LOGS.get()) return;
        LogEntry entry = getEntry(index);
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        StringBuilder sb = new StringBuilder();
        sb.append("========================================\n");
        sb.append(entry.title()).append("\n");
        sb.append("Timestamp: ").append(stamp).append("\n");
        sb.append("========================================\n\n");
        for (String line : entry.lines()) {
            sb.append(line).append("\n");
        }
        sb.append("\n[END OF LOG]\n");
        writeFileOnce("", entry.fileName(), sb.toString(), notifyChat);
    }

    public static void writeReadmeAndBase(boolean notifyChat) {
        writeFileOnce("", "README_CACHE.txt", README_CACHE, notifyChat);
        writeFileOnce("archive", "shift_log.csv", SHIFT_LOG_CSV, false);
    }

    public static void writeArchiveForPhase(int phase, boolean notifyChat) {
        writeReadmeAndBase(false);
        if (phase >= 1) {
            writeFileOnce("archive", "cipher_caesar.enc", CIPHER_CAESAR, notifyChat);
        }
        if (phase >= 2) {
            writeFileOnce("archive", "cipher_morse.txt", CIPHER_MORSE, notifyChat);
            writeFileOnce("archive", "corrupted_map.txt", CORRUPTED_MAP, false);
        }
        if (phase >= 3) {
            writeFileOnce("archive", "cipher_hex.dat", CIPHER_HEX, notifyChat);
        }
    }

    public static void writeFinalCipher(boolean notifyChat) {
        writeFileOnce("archive", "cipher_base64.b64", CIPHER_BASE64, notifyChat);
    }

    public static void writeAllArchive() {
        writeReadmeAndBase(false);
        writeFileOnce("archive", "cipher_caesar.enc", CIPHER_CAESAR, false);
        writeFileOnce("archive", "cipher_morse.txt", CIPHER_MORSE, false);
        writeFileOnce("archive", "corrupted_map.txt", CORRUPTED_MAP, false);
        writeFileOnce("archive", "cipher_hex.dat", CIPHER_HEX, false);
        writeFileOnce("archive", "cipher_base64.b64", CIPHER_BASE64, true);
    }

    public static void writeFinalEnding() {
        writeFileOnce("", "FINAL_MESSAGE.log", FINAL_MESSAGE, true);
    }

    public static void writeEmergencyLog() {
        writeFileOnce("", "EMERGENCY_LOG.txt", EMERGENCY_LOG, true);
    }

    private static void writeFileOnce(String subDir, String fileName, String content, boolean notifyChat) {
        if (!AlphaEchoConfig.WRITE_DESKTOP_LOGS.get()) return;
        String key = subDir + "/" + fileName;
        if (WRITTEN_THIS_SESSION.contains(key)) return;

        try {
            Path desktop = resolveDesktopPath();
            if (desktop == null) return;
            Path folder = subDir.isEmpty()
                    ? desktop.resolve("AlphaEcho_Logs")
                    : desktop.resolve("AlphaEcho_Logs").resolve(subDir);
            Files.createDirectories(folder);
            Path file = folder.resolve(fileName);

            WRITTEN_THIS_SESSION.add(key);
            if (!Files.exists(file)) {
                Files.writeString(file, content, StandardCharsets.UTF_8);
                if (notifyChat) {
                    Minecraft mc = Minecraft.getInstance();
                    if (mc.player != null) {
                        String shown = subDir.isEmpty() ? fileName : (subDir + "/" + fileName);
                        mc.player.displayClientMessage(
                                Component.literal("[Alpha 1.0.16_02] новый файл: Desktop/AlphaEcho_Logs/" + shown)
                                        .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC),
                                false
                        );
                    }
                }
            }
        } catch (IOException e) {
            AlphaEchoMod.LOGGER.warn("Could not write AlphaEcho file {}: {}", fileName, e.getMessage());
        }
    }

    private static Path resolveDesktopPath() {
        String home = System.getProperty("user.home");
        if (home == null || home.isBlank()) return null;
        Path oneDrive = Paths.get(home, "OneDrive", "Desktop");
        if (Files.isDirectory(oneDrive)) return oneDrive;
        Path std = Paths.get(home, "Desktop");
        if (Files.isDirectory(std)) return std;
        return std;
    }

    public static void resetSession() {
        WRITTEN_THIS_SESSION.clear();
    }
}
