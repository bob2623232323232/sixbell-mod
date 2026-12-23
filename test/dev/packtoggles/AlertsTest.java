package dev.packtoggles;

public final class AlertsTest {
    private static void check(boolean ok, String what) {
        if (!ok) throw new AssertionError(what);
    }

    public static void main(String[] args) {
        Alerts a = new Alerts();
        check(Double.isNaN(a.money("s", 5000, 1000, 0)), "first reading is only a baseline");
        check(Double.isNaN(a.money("s", 5500, 1000, 1000)), "small change waits");
        check(a.money("s", 6500, 1000, 2000) == 1500, "changes add up");
        check(Double.isNaN(a.money("s", 9000, 1000, 30_000)), "at most once a minute");
        check(a.money("s", 9000, 1000, 70_000) == 2500, "held change is sent after the gap");
        check(Double.isNaN(a.money("other", 100, 1, 200_000)), "new server is not a loss");

        check(!a.summaryDue(15, 0), "not straight away");
        check(!a.summaryDue(15, 14 * 60_000L), "not early");
        check(a.summaryDue(15, 15 * 60_000L), "after the period");
        check(!a.summaryDue(0, 100 * 60_000L), "off");

        check(a.fresh("x") && !a.fresh("x"), "a deal is posted once");
        check(!a.reached("done already", true), "old goals stay quiet");
        check(!a.reached("g", false) && a.reached("g", true) && !a.reached("g", true), "goal posts once");
        check(Alerts.safe("**a_b**").equals("\\*\\*a\\_b\\*\\*"), "formatting is escaped");
        System.out.println("AlertsTest passed");
    }
}
