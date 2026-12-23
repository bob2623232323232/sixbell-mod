package dev.packtoggles;

public class PrivateChatTest {
    public static void main(String[] args) {
        String[] yes = {"Alex whispers to you: hi", "You whisper to Alex: hi", "[Alex -> me] hi", "[me -> Alex] hi",
                "From Alex: hi", "To [VIP] Alex: hi", "[MSG] [You \u2192 Alex] hi".substring(6), "(From Alex): hi"};
        String[] no = {"<Alex> hi", "[VIP] Alex: hello", "Alex joined the game", "Welcome to the server: enjoy"};
        for (String s : yes) if (!PrivateChat.is(s)) throw new AssertionError("should be private: " + s);
        for (String s : no) if (PrivateChat.is(s)) throw new AssertionError("should be public: " + s);
        System.out.println("private chat tests passed");
    }
}
