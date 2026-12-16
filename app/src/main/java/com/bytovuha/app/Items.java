package com.bytovuha.app;

import android.content.Context;
import java.util.ArrayList;
import java.util.List;

public final class Items {
    private Items() {}

    public static final String[] TYPES = {"Аксессуар", "Одежда", "Значок", "Коллекционный предмет", "Мебель", "Декор", "Освещение", "Постер"};
    public static final String[] RARITY = {"Обычный", "Необычный", "Редкий", "Легендарный"};
    public static final int[] RCOL = {0xFF9A9AAE, 0xFF34D399, 0xFF8B5CF6, 0xFFFBBF24};

    public static final class Item {
        public final String id, name;
        public final int type, icon, price, rarity;
        Item(String id, String name, int type, int icon, int price, int rarity) {
            this.id = id; this.name = name; this.type = type; this.icon = icon; this.price = price; this.rarity = rarity;
        }
        public boolean wearable() { return type <= 2; }
        public boolean roomItem() { return type >= 4; }
    }

    public static final List<Item> ALL = new ArrayList<>();

    private static void add(String id, String name, int type, int icon, int price, int rarity) {
        ALL.add(new Item(id, name, type, icon, price, rarity));
    }

    /** Награды за уровни 2, 3, 4 ... по кругу. */
    public static final String[] LEVEL_POOL = {"acc_headband", "cloth_hoodie", "badge_bronze", "rare_orb", "acc_scarf",
            "cloth_coat", "badge_silver", "rare_relic", "badge_gold", "rare_dragon"};

    static {
        add("acc_headband", "Повязка героя", 0, R.drawable.ic_star, 0, 0);
        add("acc_scarf", "Шарф странника", 0, R.drawable.ic_star, 0, 1);
        add("acc_visor", "Кибер-визор", 0, R.drawable.ic_gem, 150, 1);
        add("acc_crown", "Корона дисциплины", 0, R.drawable.ic_crown, 0, 3);
        add("cloth_hoodie", "Худи странника", 1, R.drawable.ic_shirt, 0, 0);
        add("cloth_coat", "Плащ теней", 1, R.drawable.ic_shirt, 0, 2);
        add("cloth_jacket", "Неоновая куртка", 1, R.drawable.ic_shirt, 250, 2);
        add("cloth_tee", "Футболка героя", 1, R.drawable.ic_shirt, 80, 0);
        add("badge_first", "Значок новичка", 2, R.drawable.ic_badge, 0, 0);
        add("badge_bronze", "Бронзовый значок", 2, R.drawable.ic_badge, 0, 0);
        add("badge_silver", "Серебряный значок", 2, R.drawable.ic_badge, 0, 1);
        add("badge_gold", "Золотой значок", 2, R.drawable.ic_badge, 0, 3);
        add("badge_streak", "Значок огня", 2, R.drawable.ic_flame, 0, 2);
        add("badge_home", "Значок хранителя очага", 2, R.drawable.ic_home, 0, 2);
        add("badge_sport", "Значок атлета", 2, R.drawable.ic_run, 0, 2);
        add("badge_diary", "Значок дневника", 2, R.drawable.ic_mood, 0, 2);
        add("badge_hundred", "Значок сотни", 2, R.drawable.ic_badge, 0, 3);
        add("rare_crystal", "Кристалл тишины", 3, R.drawable.ic_gem, 0, 2);
        add("rare_orb", "Сфера рассвета", 3, R.drawable.ic_gem, 0, 2);
        add("rare_relic", "Реликвия бытовухи", 3, R.drawable.ic_gem, 0, 3);
        add("rare_dragon", "Сердце дракона", 3, R.drawable.ic_gem, 0, 3);
        add("furn_bed", "Кровать", 4, R.drawable.ic_furniture, 120, 0);
        add("furn_desk", "Рабочий стол", 4, R.drawable.ic_furniture, 100, 0);
        add("furn_chair", "Кресло", 4, R.drawable.ic_furniture, 80, 0);
        add("furn_sofa", "Диван", 4, R.drawable.ic_furniture, 200, 1);
        add("furn_shelf", "Стеллаж", 4, R.drawable.ic_furniture, 90, 0);
        add("decor_plant", "Растение", 5, R.drawable.ic_decor, 60, 0);
        add("decor_rug", "Ковёр", 5, R.drawable.ic_decor, 70, 0);
        add("decor_statue", "Статуэтка", 5, R.drawable.ic_decor, 50, 1);
        add("light_neon", "Неоновая лента", 6, R.drawable.ic_lamp, 110, 2);
        add("light_lamp", "Настольная лампа", 6, R.drawable.ic_lamp, 60, 0);
        add("poster_city", "Постер: ночной город", 7, R.drawable.ic_poster, 40, 0);
        add("poster_dragon", "Постер: дракон", 7, R.drawable.ic_poster, 40, 1);
        add("poster_hero", "Постер героя", 7, R.drawable.ic_poster, 50, 1);
    }

    public static Item byId(String id) {
        for (Item i : ALL) if (i.id.equals(id)) return i;
        return null;
    }

    public static void toggleEquip(Context c, Item it) {
        Db db = Db.get(c);
        int[] st = db.inv().get(it.id);
        boolean on = st != null && st[1] == 1;
        for (Item o : ALL) if (o.type == it.type) db.setEquipped(o.id, false);
        if (!on) db.setEquipped(it.id, true);
    }

    public static boolean buy(Context c, Item it) {
        if (Prefs.coins(c) < it.price) return false;
        Prefs.addCoins(c, -it.price);
        Db.get(c).give(it.id);
        return true;
    }
}
