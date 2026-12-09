package com.pantzer101.fuoadditions.bunker;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/**
 * A bunker's puzzle: the clue files on its computer and the answer that opens it.
 * Everything comes from the bunker's seed, so the same bunker always has the same puzzle.
 * <ul>
 * <li>PASSWORD: a password pieced together from emails and notes.</li>
 * <li>CIPHER: a code encrypted with a letter shift; the shift is hidden in another file.</li>
 * </ul>
 * The computer browses these files with the VAULT-OS program ({@link #BROWSER}), which starts on boot.
 */
public final class BunkerPuzzle {
    public enum Kind {
        PASSWORD, CIPHER;

        public String id() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    private static final String[] NAMES = { "Dana", "Marcus", "Priya", "Tomas", "Evelyn", "Hiro", "Nadia", "Oscar",
            "Lena", "Felix", "Rosa", "Arjun", "Clara", "Viktor", "Imani", "Jonah", "Sofia", "Bram", "Yara", "Elliot" };
    private static final String[] PETS = { "Biscuit", "Pepper", "Waffles", "Juniper", "Mochi", "Rufus", "Pickle",
            "Clementine", "Ziggy", "Noodle", "Basil", "Pumpkin", "Otis", "Maple", "Turnip", "Gizmo", "Hazel", "Sprocket" };
    private static final String[] PET_TYPES = { "dog", "cat", "parrot", "hamster", "goldfish", "tortoise" };
    private static final String[] PET_ACTIVITIES = { "chasing the mail drone", "asleep on the keyboard",
            "stuck behind the radiator", "in a tiny hat", "judging me", "eating the fern" };
    /** Life events for the password puzzle: how the email says it, and the photo caption. */
    static final String[][] EVENTS = {
            { "we moved into the new house", "Moving day! Finally in the new house" },
            { "I got married", "Our wedding day" },
            { "I graduated", "Graduation day, finally" },
            { "I bought my first car", "Picked up my first car" },
            { "I started working here", "First day at the bunker" },
            { "I ran my first marathon", "Finished my first marathon" } };
    /** Numbers the cipher key can come from: the staff list column, and how the memo describes it. */
    static final String[][] CIPHER_KEYS = {
            { "floor", "the floor my office is on" },
            { "desk", "my desk number" },
            { "ext", "my phone extension" } };
    // Cipher codes are three of these 3-letter words, like FOX-OAK-GEM
    private static final String[] WORDS = { "ASH", "BAY", "COG", "DEN", "ELM", "FOX", "GEM", "HUB", "ICE", "JAR",
            "KEY", "LOG", "MAP", "NET", "OAK", "PEG", "RAM", "SKY", "TAR", "URN", "VAT", "WEB", "YAK", "ZIP",
            "OWL", "ORE", "ARC", "BOX", "CUP", "DOT" };

    /** The file browser that runs when the bunker's computer turns on. */
    public static final String BROWSER = loadBrowser();

    /** Names for the encrypted files. The real code and the decoy both pick from these, so the name gives nothing away. */
    private static final String[] CODE_FILES = { "vault_code.enc", "data.enc", "key.enc", "backup.enc", "archive.enc", "secure.enc" };

    private final Kind kind;
    private final Map<String, String> files = new LinkedHashMap<>();
    /** Which path each clue ended up at, like "photos" -> "album.txt". Names are random per bunker. */
    private final Map<String, String> roles = new HashMap<>();
    private String answer;

    private BunkerPuzzle(Kind kind) {
        this.kind = kind;
    }

    public Kind kind() {
        return kind;
    }

    /** The bunker's files, by path (e.g. "mail/memo.txt"). */
    public Map<String, String> files() {
        return Collections.unmodifiableMap(files);
    }

    public String answer() {
        return answer;
    }

    public static BunkerPuzzle generate(long seed, Kind kind) {
        Random random = new Random(seed);
        BunkerPuzzle puzzle = new BunkerPuzzle(kind);
        switch (kind) {
            case PASSWORD -> puzzle.makePassword(random);
            case CIPHER -> puzzle.makeCipher(random);
        }
        puzzle.addFiller(random); // after the puzzle, so it never changes the answer
        return puzzle;
    }

    private static String loadBrowser() {
        try (InputStream in = BunkerPuzzle.class.getResourceAsStream("/data/fuoadditions/lua/vault.lua")) {
            if (in == null) throw new IllegalStateException("vault.lua is missing from the mod jar");
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Case and surrounding spaces don't matter. */
    public boolean isCorrect(String guess) {
        return answer != null && normalize(guess).equals(normalize(answer));
    }

    private static String normalize(String s) {
        return s.trim().toLowerCase(Locale.ROOT);
    }

    // ------------------------------------------------------------------ PASSWORD: buried in emails and notes

    private void makePassword(Random random) {
        String owner = pick(random, NAMES);
        // Three pets and three dated life events; the email says which pet and which event make the password
        List<String> petNames = pickDistinct(random, PETS, 3);
        List<String> petTypes = pickDistinct(random, PET_TYPES, 3);
        List<String[]> events = new ArrayList<>(List.of(EVENTS));
        Collections.shuffle(events, random);
        events = events.subList(0, 3);
        List<Integer> years = new ArrayList<>();
        while (years.size() < 3) {
            int year = 1990 + random.nextInt(35);
            if (!years.contains(year)) years.add(year);
        }
        String pet = petNames.get(0).toLowerCase(Locale.ROOT);
        String year = Integer.toString(years.get(0));
        boolean yearFirst = random.nextBoolean();
        answer = yearFirst ? year + pet : pet + year;

        files.put("readme.txt", """
                === VAULT TERMINAL ===
                This vault is sealed. Its owner's password opens it.

                To try a password, pick ENTER PASSWORD \
                at the bottom of the main folder.
                """);
        String petPart = "my " + petTypes.get(0) + "'s name";
        String yearPart = "the year " + events.get(0)[0];
        String rule = yearFirst ? yearPart + ", followed by " + petPart : petPart + ", followed by " + yearPart;
        String request = place(random, "request", "mail/it_support.txt", "mail/password_reset.txt", "mail/ticket_4471.txt", "mail/help_please.txt", "mail/urgent.txt");
        files.put(request, """
                From: %s
                To: IT Support
                Subject: vault password (again)

                Please reset the vault password to what it always is: \
                %s. All lowercase, no spaces.
                """.formatted(owner, rule));
        files.put(request.replace("mail/", "mail/re_"), """
                From: IT Support
                To: %s
                Subject: RE: vault password (again)

                Done. Please stop using your pets as passwords.
                """.formatted(owner));
        List<String> activities = pickDistinct(random, PET_ACTIVITIES, 3);
        List<String> captions = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            captions.add(petNames.get(i) + " (our " + petTypes.get(i) + ") " + activities.get(i));
            captions.add(events.get(i)[1] + " - " + years.get(i));
        }
        captions.add(owner + "'s birthday cake (it caught fire)");
        Collections.shuffle(captions, random);
        files.put(place(random, "photos", "photos.txt", "album.txt", "pictures.txt", "family.txt", "notes/captions.txt"),
                "PHOTO LOG\n\n" + String.join("\n", captions) + "\n");
        files.put(place(random, "todo", "notes/todo.txt", "notes/chores.txt", "notes/reminders.txt", "todo.txt"), """
                - feed %s
                - clean up after %s
                - take %s to the vet
                - fix the backup generator
                - stop writing passwords on sticky notes
                """.formatted(petNames.get(1), petNames.get(0), petNames.get(2)));
        // Red herring: wrong pets and wrong years, none of which work
        List<String> old = new ArrayList<>(List.of(
                petNames.get(1).toLowerCase(Locale.ROOT) + years.get(1 + random.nextInt(2)),
                years.get(2) + petNames.get(2).toLowerCase(Locale.ROOT),
                owner.toLowerCase(Locale.ROOT) + "123",
                "password" + (1 + random.nextInt(9))));
        Collections.shuffle(old, random);
        files.put(place(random, "old_passwords", "notes/logins.txt", "notes/passwords.txt", "notes/keep_safe.txt", "notes/misc.txt"),
                "OLD PASSWORDS (all expired, IT made me change them)\n\n- " + String.join("\n- ", old) + "\n");
    }

    // ------------------------------------------------------------------ CIPHER: letter shift

    private void makeCipher(Random random) {
        List<String> staff = pickDistinct(random, NAMES, 5);
        String owner = staff.get(0);
        List<String> words = pickDistinct(random, WORDS, 3);
        answer = String.join("-", words);
        // Every person has a floor, desk and extension; the memo says which one is the key
        int[][] numbers = new int[staff.size()][CIPHER_KEYS.length];
        for (int[] person : numbers) {
            person[0] = 1 + random.nextInt(12);  // floor
            person[1] = 1 + random.nextInt(25);  // desk
            person[2] = 1 + random.nextInt(25);  // ext
        }
        int keyType = random.nextInt(CIPHER_KEYS.length);
        int shift = numbers[0][keyType];
        boolean forward = random.nextBoolean();
        boolean signed = random.nextBoolean();

        files.put("readme.txt", """
                === VAULT TERMINAL ===
                This vault is sealed. The code is kept in a .enc file \
                on this terminal, but it's encrypted.

                Once you've decoded it, pick ENTER PASSWORD \
                at the bottom of the main folder.
                """);
        files.put(place(random, "code", CODE_FILES), shiftLetters(answer, forward ? shift : -shift) + "\n");
        String body = ("I've encrypted the vault code by shifting every letter %s in the alphabet (%s). "
                + "The number of places is %s, so only I'll know it.").formatted(
                forward ? "forward" : "back",
                forward ? "Z wraps back around to A" : "A wraps back around to Z",
                CIPHER_KEYS[keyType][1]);
        String memo = signed
                ? "To: me\nSubject: vault code\n\n" + body + "\n\n- " + owner + "\n"
                : "From: " + owner + "\nSubject: vault code\n\n" + body + "\n";
        files.put(place(random, "memo", "mail/memo.txt", "mail/note_to_self.txt", "mail/encryption.txt", "mail/important.txt", "notes/reminder.txt"), memo);
        StringBuilder directory = new StringBuilder("STAFF DIRECTORY\n\n");
        List<Integer> order = new ArrayList<>(List.of(0, 1, 2, 3, 4));
        Collections.shuffle(order, random);
        for (int i : order) {
            directory.append("%-8s floor %-3d desk %-3d ext %d\n".formatted(staff.get(i), numbers[i][0], numbers[i][1], numbers[i][2]));
        }
        files.put(place(random, "directory", "directory.txt", "staff.txt", "contacts.txt", "phonebook.txt", "hr/staff_list.txt"), directory.toString());

        // Red herring: last year's code, which no longer works
        String oldCode;
        do {
            oldCode = String.join("-", pickDistinct(random, WORDS, 3));
        } while (decodesTo(oldCode, answer));
        String oldFile = place(random, "old_code", CODE_FILES);
        files.put(oldFile, shiftLetters(oldCode, 1 + random.nextInt(25)) + "\n");
        files.put(place(random, "security", "mail/security.txt", "mail/warning.txt", "mail/please_read.txt", "mail/notice.txt"), """
                From: Security
                To: All staff
                Subject: %s

                %s is from last year's lock system and does nothing now. \
                Whoever keeps copying it onto this terminal, please stop.
                """.formatted(oldFile, oldFile));
    }

    // ------------------------------------------------------------------ filler: files that don't help at all

    private void addFiller(Random random) {
        String a = pick(random, NAMES), b = pick(random, NAMES), c = pick(random, NAMES);
        String day = pick(random, new String[] { "Monday", "Tuesday", "Wednesday", "Thursday", "Friday" });
        List<Map.Entry<String, String>> pool = new ArrayList<>(List.of(
                Map.entry("logs/system.log", """
                        [00:00:01] VAULT-OS boot
                        [00:00:02] Memory check... OK
                        [00:00:02] Lock module... OK
                        [00:00:03] Backup generator... FAULT
                        [00:00:03] Backup generator... FAULT
                        [00:00:04] Backup generator... ignoring
                        [00:00:05] Ready
                        """),
                Map.entry("logs/door.log", """
                        %s - badge in
                        %s - badge in
                        %s - badge DENIED
                        %s - badge DENIED
                        %s - badge out
                        """.formatted(a, b, c, c, a)),
                Map.entry("mail/cafeteria.txt", """
                        From: Cafeteria
                        To: All staff
                        Subject: menu change

                        %s's soup is cancelled again. We are out of everything except beans. \
                        It is bean week now.
                        """.formatted(day)),
                Map.entry("mail/stapler.txt", """
                        From: %s
                        To: %s
                        Subject: my stapler

                        I know you have it. It's red. Give it back.
                        """.formatted(a, b)),
                Map.entry("mail/newsletter.txt", """
                        From: The Bunker Bulletin
                        Subject: issue #%d

                        Employee of the month: %s, for fixing the coffee machine. \
                        The coffee machine has since broken again.
                        """.formatted(10 + random.nextInt(90), c)),
                Map.entry("notes/shopping.txt", """
                        - beans
                        - more beans
                        - batteries
                        - a new stapler (red)
                        """),
                Map.entry("games/high_scores.txt", """
                        WORM - HIGH SCORES

                        1. %s ...... %d
                        2. %s ...... %d
                        3. %s ...... %d
                        """.formatted(a, 900 + random.nextInt(100), b, 500 + random.nextInt(300), c, random.nextInt(50))),
                Map.entry("drafts/poem.txt", """
                        Ode to the Generator

                        O generator, humming low,
                        why do you fault? I do not know.
                        """),
                Map.entry("maintenance/report.txt", """
                        MAINTENANCE REPORT

                        Ventilation: fine
                        Lights: mostly fine
                        Backup generator: still broken
                        Mystery noise in the walls: under investigation
                        """)));
        Collections.shuffle(pool, random);
        for (Map.Entry<String, String> file : pool.subList(0, 4)) files.putIfAbsent(file.getKey(), file.getValue());
    }

    /** Whether some letter shift turns {@code code} into {@code answer}. */
    static boolean decodesTo(String code, String answer) {
        for (int shift = 0; shift < 26; shift++) {
            if (shiftLetters(code, shift).equals(answer)) return true;
        }
        return false;
    }

    static String shiftLetters(String text, int shift) {
        StringBuilder out = new StringBuilder();
        for (char c : text.toCharArray()) {
            out.append(c >= 'A' && c <= 'Z' ? (char) ('A' + Math.floorMod(c - 'A' + shift, 26)) : c);
        }
        return out.toString();
    }

    // ------------------------------------------------------------------ helpers

    /** Picks a random, unused path for a clue file and remembers it under {@code role}. */
    private String place(Random random, String role, String... options) {
        List<String> free = new ArrayList<>();
        for (String option : options) if (!files.containsKey(option)) free.add(option);
        String path = free.get(random.nextInt(free.size()));
        roles.put(role, path);
        return path;
    }

    /** The text of a clue file by its role (for tests). */
    String file(String role) {
        return files.get(roles.get(role));
    }

    /** Where a clue file ended up (for tests). */
    String pathOf(String role) {
        return roles.get(role);
    }

    private static String pick(Random random, String[] options) {
        return options[random.nextInt(options.length)];
    }

    private static List<String> pickDistinct(Random random, String[] options, int count) {
        List<String> all = new ArrayList<>(List.of(options));
        Collections.shuffle(all, random);
        return all.subList(0, count);
    }
}
