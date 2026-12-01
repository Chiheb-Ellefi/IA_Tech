package com.iatechnology.platform.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertTrue;

class CaptchaTest {

    private final Captcha captcha = new Captcha("test-secret-for-captcha-0123456789");

    private static String answer(String question) {
        String[] p = question.replace(" = ?", "").split(" \\+ ");
        return String.valueOf(Integer.parseInt(p[0]) + Integer.parseInt(p[1]));
    }

    @Test
    void rightAnswerAcceptedWrongOrLateRefused() {
        Captcha.Challenge c = captcha.create(1000);
        String good = answer(c.question());
        assertTrue(captcha.check(c.token(), good, 999));
        assertTrue(!captcha.check(c.token(), String.valueOf(Integer.parseInt(good) + 1), 999));
        assertTrue(!captcha.check(c.token(), good, 1000));
        assertTrue(!new Captcha("another-secret-0123456789-0123456789").check(c.token(), good, 1));
        for (String bad : new String[] {"", ".", "abc", "a.b.c"}) {
            assertTrue(!captcha.check(bad, good, 1));
        }
        assertTrue(!captcha.check(c.token(), "x", 1));
    }
}
