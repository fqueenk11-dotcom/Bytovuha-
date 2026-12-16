package com.bytovuha.app;

public class Quest {
    public long id;
    public String title = "";
    public String desc = "";
    public int cat;          // 0..4, см. Game.CATS
    public int diff = 1;     // 0..3, см. Game.DIFF
    public int stat = 3;     // 0..4, см. Game.STATS
    public long due;         // epoch day, 0 = без срока
    public int rep;          // 0 один раз, 1 каждый день, 2 каждую неделю
    public int remind = -1;  // минуты от полуночи, -1 = без напоминания
    public int done;         // для разовых заданий

    public int xp() { return Game.XP[diff]; }
    public int coins() { return Game.XP[diff] / 2; }
}
