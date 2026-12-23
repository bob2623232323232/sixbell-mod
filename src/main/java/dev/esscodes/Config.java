package dev.esscodes;

import java.util.ArrayList;
import java.util.List;

/** All user settings. Saved to config/esscodes/config.json. Theme and Discord settings live in the Sixbell Studios settings (trim-studio.properties / packtoggles.json). */
public class Config {
    /** DonutSMP writes "$ 313,162,724" or "$ 105K": optional space after the $, and K/M/B/T suffixes. */
    public static final String DEFAULT_BAL_REGEX = "\\$\\s*([0-9][0-9,]*(?:\\.[0-9]+)?[KkMmBbTt]?)(?![A-Za-z])";
    static final String OLD_BAL_REGEX = "\\$([0-9][0-9,]*(?:\\.[0-9]+)?)";
    static final String OLD_AH_PRICE = "(?i)(?:price|cost|bin|buy)[^0-9$]*\\$?\\s*([0-9][0-9,]*(?:\\.[0-9]+)?[kmb]?)";
    public static final String DEFAULT_AH_PRICE = "(?i)(?:price|cost|bin|buy)[^0-9$]*\\$?\\s*([0-9][0-9,]*(?:\\.[0-9]+)?[kmbt]?)(?![a-z])";

    // ---- Balance tracker ----
    /** Old on/off switch. Only read once to migrate old saves to balMode (see get()). */
    public boolean balEnabled = true;
    /** How often /bal is sent: 0 = Auto (every balIntervalSeconds), 1 = Once per server join, 2 = Off (only the R button asks). */
    public int balMode = 0;
    public String balCommand = "bal";
    /** Text the server's reply contains, for unusual wording. Empty = work it out automatically. */
    public String balWord = "";
    /** Group 1 must be the number. */
    public String balRegex = DEFAULT_BAL_REGEX;
    public int balIntervalSeconds = 30;
    public boolean hideBalReply = true;
    public double goal = 50000;
    /** Write the readable stats + history files into the "money" folder of the game folder. */
    public boolean moneyFiles = true;

    // ---- Money HUD + notifications ----
    public boolean hudEnabled = true;
    /** 0 top-left, 1 top-right, 2 bottom-left, 3 bottom-right. */
    public int hudCorner = 1;
    public int hudOffsetX = 6;
    public int hudOffsetY = 56;
    /** Pop-ups saying how much you gained or spent. */
    public boolean notifEnabled = true;
    /** Ignore changes smaller than this. */
    public int notifMin = 1;
    public int notifSeconds = 5;

    // ---- Combo tracker ----
    public int comboTimeoutMs = 3000;

    // ---- Auction house scanner ----
    /** A container screen whose title contains this (any case) is treated as the /ah menu. */
    public String ahTitle = "auction";
    /** Also treat any chest-style menu as /ah when its items have both a price and a seller line (DonutSMP's title can vary). */
    public boolean ahAutoDetect = true;
    /** Run against each lore line. Group 1 = price, k/m/b suffixes are understood. */
    public String ahPriceRegex = DEFAULT_AH_PRICE;
    public String ahSellerRegex = "(?i)(?:seller|listed by|owner)\\W+([A-Za-z0-9_]{3,16})";
    public String ahTimeRegex = "(?i)(?:expires?(?: in)?|ends?(?: in)?|time left)\\W+(.+)";
    public List<String> watchlist = new ArrayList<>();
    /** Tint listings in the /ah menu green (cheap) or red (pricey) compared to the item's usual price. */
    public boolean ahOverlay = true;
    /** Add "Worth: $x" (from recorded /ah prices) to item tooltips. */
    public boolean showWorth = true;
    /** Green box when a listing is at least this many % under the usual price. */
    public int ahOverlayMinPct = 3;
    /** Red box when a listing is at least this many % over the usual price. */
    public int ahOverMinPct = 3;
    public boolean ahShowCheap = true;
    public boolean ahShowOver = true;

    // ---- Team ----
    /** Master switch for the team balance updater. Off = no /bal <name> commands are sent. */
    public boolean teamEnabled = true;
    /** Old global teammate list. Teammates are saved per server now (TeamTracker); this is only read once to migrate. */
    public List<String> teammates = new ArrayList<>();
    /** Ask for each teammate's balance once per server join instead of every teamIntervalSeconds. */
    public boolean teamOnce = false;
    /** {name} is replaced with the teammate's name. */
    public String teamBalCommand = "bal {name}";
    /** Every teammate gets checked once per this many seconds. */
    public int teamIntervalSeconds = 60;
    public boolean teamIncludeMe = true;
    /** Only accept a reply as a teammate's balance if it contains their name. Stops it clashing with your own /bal. */
    public boolean teamRequireName = true;

    // ---- Bank helper ----
    public String bankTitle = "bank";
    /** Exact title of a menu you marked with the "Bank helper" button. Used when the title doesn't contain bankTitle. */
    public String bankScreenTitle = "";
    public int coinsPerBag = 64;
    /** Items in your inventory whose name contains this count as bags. */
    public String bagName = "bag";
    /** Searched in the bank menu's item names and lore. Group 1 = coins in the bank. */
    public String bankCoinsRegex = "(?i)([0-9][0-9,]*)\\s*coins";
    /** Slot clicked once per bag (counted from 0, top-left of the bank menu). */
    public int bankMakeSlot = 22;
    /** Slot clicked to open a bag when deconverting. -1 = use the anvil (found automatically). */
    public int bankDeconvertSlot = -1;
    /** Mouse button used on each slot: 0 = left click, 1 = right click. Set automatically when you use "Set make/deconvert slot". */
    public int bankMakeButton = 0;
    public int bankDeconvertButton = 0;
    /** Making a bag = click the red wool (left click), wait a tick, then click the anvil (right click). -1 = find the slot automatically. */
    public int bankWoolSlot = -1;
    public int bankWoolButton = 0;
    public int bankAnvilSlot = -1;
    public int bankAnvilButton = 1;
    /** Ticks to wait between the wool click and the anvil click. */
    public int bankStepTicks = 1;
    /** If set, used instead of clicking. {bags} and {coins} are filled in. Sent once for the whole amount. */
    public String bankMakeCommand = "";
    public String bankDeconvertCommand = "";
    /** 0 Safe, 1 Fast, 2 Turbo, 3 Max. */
    public int bankSpeed = 1;
    /** Reopen the bank with /bank if the menu closes in the middle of a run (up to 3 times). */
    public boolean bankAutoReopen = true;
    /** Bumped when the bank defaults change, so old saved configs get the new ones once. */
    public int bankLayoutV = 2;
    /** Bumped when the money / auction defaults change (DonutSMP formats). */
    public int moneyV = 0;

    /** True while the /bal check is allowed to run by itself (Auto or Once). */
    public boolean balOn() { return balMode != 2; }

    private static Config instance;

    public static Config get() {
        if (instance == null) {
            instance = Store.load("config.json", Config.class, new Config());
            if (instance.moneyV < 1) { // DonutSMP: "$ 105K" style balances and K/M/B prices. Only replaces untouched defaults.
                instance.moneyV = 1;
                if (OLD_BAL_REGEX.equals(instance.balRegex)) instance.balRegex = DEFAULT_BAL_REGEX;
                if (OLD_AH_PRICE.equals(instance.ahPriceRegex)) instance.ahPriceRegex = DEFAULT_AH_PRICE;
                Store.save("config.json", instance);
            }
            if (instance.moneyV < 2) { // the old "Track balance" switch became the Auto / Once / Off mode
                instance.moneyV = 2;
                if (!instance.balEnabled) instance.balMode = 2;
                Store.save("config.json", instance);
            }
            if (instance.bankLayoutV < 2) { // old saves: deconvert = left click the anvil, like Pyra Insights
                instance.bankLayoutV = 2;
                instance.bankDeconvertSlot = -1;
                instance.bankDeconvertButton = 0;
                instance.bankAutoReopen = true;
                Store.save("config.json", instance);
            }
        }
        return instance;
    }

    public static void save() {
        Store.save("config.json", get());
    }
}
