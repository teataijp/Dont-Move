package com.dontmove.item;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;

/** A four-function pocket calculator with immediate execution. Pure. */
public final class Calc {
    private static final int DIGITS = 10;
    private BigDecimal acc = BigDecimal.ZERO; private String entry = ""; private char op = 0; private boolean error;

    public void key(char c) {
        if (c == 'C') { acc = BigDecimal.ZERO; entry = ""; op = 0; error = false; return; }
        if (error) return;
        if (c >= '0' && c <= '9') { if (entry.replace(".", "").length() < DIGITS) entry = entry.equals("0") ? "" + c : entry + c; }
        else if (c == '.') { if (!entry.contains(".")) entry = (entry.isEmpty() ? "0" : entry) + "."; }
        else if ("+-*/=".indexOf(c) >= 0) {
            if (!entry.isEmpty()) {
                BigDecimal v = new BigDecimal(entry.endsWith(".") ? entry + "0" : entry); entry = "";
                switch (op) {
                    case '+' -> acc = acc.add(v); case '-' -> acc = acc.subtract(v); case '*' -> acc = acc.multiply(v, MathContext.DECIMAL64);
                    case '/' -> { if (v.signum() == 0) { error = true; return; } acc = acc.divide(v, MathContext.DECIMAL64); }
                    default -> acc = v;
                }
                if (acc.abs().compareTo(new BigDecimal("9999999999")) > 0) { error = true; return; }
            }
            op = c == '=' ? 0 : c;
        }
    }

    public String text() {
        if (error) return "ERROR";
        if (!entry.isEmpty()) return entry;
        int whole = Math.max(1, acc.precision() - acc.scale());
        BigDecimal r = acc.setScale(Math.max(0, DIGITS - whole), RoundingMode.HALF_UP).stripTrailingZeros();
        return r.signum() == 0 ? "0" : r.toPlainString();
    }
}
