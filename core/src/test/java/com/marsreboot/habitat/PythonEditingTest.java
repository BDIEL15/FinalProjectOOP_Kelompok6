package com.marsreboot.habitat;

/** Dependency-free behavioral checks using | as the caret marker. */
public final class PythonEditingTest {
    private static int count;
    public static void main(String[] args) {
        edit("for x in range(4):|", '\n', false, "for x in range(4):\n    |");
        edit("    if can_harvest(): # check|", '\r', false, "    if can_harvest(): # check\n        |");
        edit("    harvest()|", '\n', false, "    harvest()\n    |");
        edit("print('not a block:')|", '\n', false, "print('not a block:')\n|");
        edit("# for x in range(4):|", '\n', false, "# for x in range(4):\n|");
        edit("call(\n    item,|", '\n', false, "call(\n    item,\n    |");
        edit("\tif x:|", '\n', false, "\tif x:\n\t    |");
        edit("a|", '\t', false, "a   |");
        edit("    |", '\t', false, "        |");
        edit("        harvest()|", '\t', true, "    harvest()|");
        edit("      |", '\b', false, "    |");
        edit("print|", '(', false, "print(|)");
        edit("items = |", '[', false, "items = [|]");
        edit("data = |", '{', false, "data = {|}");
        edit("print(|)", ')', false, "print()|");
        edit("print(|)", '\b', false, "print|");
        edit("print(|)", '\n', false, "print(\n    |\n)");
        edit("value = |", '"', false, "value = \"|\"");
        edit("value = \"text|\"", '"', false, "value = \"text\"|");
        check(PythonEditing.edit("# (", 3, 3, '(', false) == null, "comment not paired");
        check(PythonEditing.edit("'hello", 6, 6, '(', false) == null, "string not paired");
        check(PythonEditing.edit("abc", 1, 1, '(', false) == null, "middle of identifier not paired");
        var wrap = PythonEditing.edit("abc", 0, 3, '(', false);
        check(wrap.text().equals("(abc)") && wrap.anchor()==1 && wrap.cursor()==4,"wrap selection");
        var indent = PythonEditing.edit("a\nb\nc", 0, 4, '\t', false);
        check(indent.text().equals("    a\n    b\nc"),"selection ending at next line excludes that line");
        var outdent = PythonEditing.edit(indent.text(), indent.anchor(), indent.cursor(), '\t', true);
        check(outdent.text().equals("a\nb\nc"),"multiline dedent restores text");
        syntaxTokens();
        System.out.println("PASS: " + count + " Python editor transformation and syntax assertions.");
    }
    private static void syntaxTokens() {
        kinds("for x in range(4):", "for:KEYWORD", "in:KEYWORD", "range:BUILTIN", "4:NUMBER");
        kinds("if needs_water():\n    water()", "if:KEYWORD", "needs_water:ROBOT", "water:ROBOT");
        kinds("move(\"east\") # water()", "move:ROBOT", "\"east\":STRING", "# water():COMMENT");
        kinds("x = '# bukan komentar'", "'# bukan komentar':STRING");
        kinds("s = 'a\\'b' + r\"c\"", "'a\\'b':STRING", "r\"c\":STRING");
        kinds("s = \"\"\"satu\nif dua\"\"\"\nmove", "\"\"\"satu\nif dua\"\"\":STRING", "move:ROBOT");
        kinds("s = '''belum selesai\nif", "'''belum selesai\nif:STRING");
        kinds("s = 'belum selesai\nif", "'belum selesai:STRING", "if:KEYWORD");
        kinds("s = 'akhir\\", "'akhir\\:STRING");
        kinds("format = iffy + harvest2 + robot.move");
        kinds("a1 = 0xFF + 1_000 + 2.5e-3 + .5", "0xFF:NUMBER", "1_000:NUMBER", "2.5e-3:NUMBER", ".5:NUMBER");
        kinds("None is not True", "None:KEYWORD", "is:KEYWORD", "not:KEYWORD", "True:KEYWORD");
        check(PythonSyntax.tokenize("").isEmpty(), "empty source has no tokens");
        for (String source : new String[]{"é = 'ü' # ñ\n\t$?", "'", "\"\"\"", "f", "rb'", "1.", "\\", "#", "x = 3\r\n"}) {
            int end = 0;
            for (var token : PythonSyntax.tokenize(source)) {
                check(token.start() == end && token.end() > token.start(), "tokens are contiguous: " + source);
                end = token.end();
            }
            check(end == source.length(), "tokens cover the whole source: " + source);
        }
    }
    private static void kinds(String source, String... expected) {
        var actual = PythonSyntax.tokenize(source).stream().filter(t -> t.kind() != PythonSyntax.Kind.TEXT)
            .map(t -> source.substring(t.start(), t.end()) + ":" + t.kind()).toList();
        check(actual.equals(java.util.List.of(expected)), source + " -> " + actual);
    }
    static void edit(String before,char key,boolean shift,String expected) {
        int pos=before.indexOf('|'); String text=before.replace("|", "");
        var result=PythonEditing.edit(text,pos,pos,key,shift);
        check(result!=null && (result.text().substring(0,result.cursor())+"|"+result.text().substring(result.cursor())).equals(expected),before+" -> "+result);
    }
    static void check(boolean value,String message) { if(!value)throw new AssertionError(message);count++; }
}
