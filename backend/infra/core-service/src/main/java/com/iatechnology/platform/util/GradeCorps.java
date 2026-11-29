package com.iatechnology.platform.util;

/**
 * Corps (A or B) deduced from a grade, as described in the cahier des charges (§15.4, F3):
 * corps A = Professeur, Maître de Conférences, Maître Technologue;
 * corps B = Maître Assistant, Technologue, Assistant Technologue (and assimilated).
 * "Cadres équivalents assistant" (assistant contractuel, post-doc...) have no corps.
 * Kept in one place so the correspondence table can later be made configurable.
 */
public final class GradeCorps {

    private GradeCorps() {}

    public static String corpsOf(String grade) {
        String g = TextUtil.fold(grade);
        if (g.isEmpty()) return null;
        if (g.startsWith("professeur") || g.equals("maitre de conferences") || g.equals("maitre technologue")) {
            return "A";
        }
        if (g.equals("maitre assistant") || g.equals("technologue") || g.equals("assistant technologue")) {
            return "B";
        }
        return null;
    }
}
