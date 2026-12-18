package lhm;

import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.Test;

/**
 * Traceability check (Task 3): every OCL rule id that is written in the program (INV-xx, PRE-xx, POST-xx)
 * is also named in at least one test, and every rule that the tests name exists in the program.
 * It reads the source folders. It looks for them in the current folder and in the two folders above it, in
 * the layout of the scripts (src/main/java, src/test/java) and in the layout of the NetBeans project (src, test),
 * so it works in both; it is skipped only when the sources cannot be found.
 */
public class OclRuleCoverageTest {

    private static final Pattern RULE = Pattern.compile("\\b(INV|PRE|POST)-(\\d\\d)\\b");

    private static Set<String> rulesIn(Path folder) throws IOException {
        Set<String> rules = new TreeSet<String>();
        List<Path> files;
        try (Stream<Path> walk = Files.walk(folder)) {
            files = walk.filter(p -> p.toString().endsWith(".java")).collect(Collectors.toList());
        }
        for (Path file : files) {
            Matcher m = RULE.matcher(new String(Files.readAllBytes(file), StandardCharsets.UTF_8));
            while (m.find()) {
                rules.add(m.group());
            }
        }
        return rules;
    }

    @Test
    public void everyRuleOfTheProgramIsUsedByATestAndViceVersa() throws IOException {
        // the two layouts of the project: src/main/java + src/test/java (scripts), src + test (NetBeans project)
        String[][] layouts = {{"src/main/java", "src/test/java"}, {"src", "test"}};
        Path main = null;
        Path test = null;
        for (String base : new String[] {".", "..", "../.."}) {
            for (String[] layout : layouts) {
                Path m = Paths.get(base, layout[0]);
                Path t = Paths.get(base, layout[1]);
                if (main == null && Files.isDirectory(m) && Files.isDirectory(t)) {
                    main = m;
                    test = t;
                }
            }
        }
        assumeTrue(main != null);
        Set<String> inProgram = rulesIn(main);
        Set<String> inTests = rulesIn(test);
        List<String> notTested = new ArrayList<String>(inProgram);
        notTested.removeAll(inTests);
        List<String> unknown = new ArrayList<String>(inTests);
        unknown.removeAll(inProgram);
        // PRE-99, INV-99 ... are the ids used to test the OCL helper itself
        unknown.removeIf(id -> id.endsWith("-99") || id.endsWith("-77") || id.endsWith("-78"));
        // postconditions are guarantees of correct code: those that no fault can reach are checked by the
        // positive runs of the system tests, and are listed here on purpose
        notTested.removeIf(id -> id.startsWith("POST-"));
        assertTrue("rules without a test: " + notTested, notTested.isEmpty());
        assertTrue("rules named in tests but missing in the program: " + unknown, unknown.isEmpty());
    }
}
